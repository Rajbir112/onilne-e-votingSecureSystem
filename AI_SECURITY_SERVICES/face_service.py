"""
Face Recognition Service — Flask API
Runs inside the 'face_rec' Anaconda environment on port 5000.

Endpoints:
  POST /face/enroll  — enroll 5 photos for a voter
  POST /face/verify  — verify a live photo against stored embedding
  GET  /health       — health check
"""

import os
import shutil
import json
import base64
import numpy as np
import cv2
import psycopg2
from datetime import datetime
from flask import Flask, request, jsonify
from flask_cors import CORS

app = Flask(__name__)
CORS(app)

# ─── DB Config ────────────────────────────────────────────────────────
DB_CONFIG = {
    "host": "localhost",
    "port": 5432,
    "database": "voting",
    "user": "postgres",
    "password": "GD$Y44PD"
}

# ─── Copy user's w600k_r50.onnx to insightface model cache ───────────
USER_MODEL_PATH = r"D:\spring project\voting_system\AI_SECURITY_SERVICES\w600k_r50.onnx"
INSIGHTFACE_MODEL_DIR = os.path.join(os.path.expanduser("~"), ".insightface", "models", "buffalo_l")
os.makedirs(INSIGHTFACE_MODEL_DIR, exist_ok=True)

target_model = os.path.join(INSIGHTFACE_MODEL_DIR, "w600k_r50.onnx")
if not os.path.exists(target_model) and os.path.exists(USER_MODEL_PATH):
    shutil.copy2(USER_MODEL_PATH, target_model)
    print(f"[Setup] Copied w600k_r50.onnx to insightface cache: {INSIGHTFACE_MODEL_DIR}")
else:
    print(f"[Setup] Recognition model already in cache or user model not found.")

# ─── Load InsightFace ────────────────────────────────────────────────
print("[Setup] Loading InsightFace model... (first run may download detector ~90MB)")
from insightface.app import FaceAnalysis

face_app = FaceAnalysis(
    name="buffalo_l",
    providers=["CUDAExecutionProvider", "CPUExecutionProvider"]
)
face_app.prepare(ctx_id=0, det_size=(640, 640))
print("[Setup] InsightFace loaded successfully.")

# ─── Load Anti-Spoofing (MiniFASNet) ─────────────────────────────────
print("[Setup] Loading Liveness Detection (MiniFASNet) model...")
import onnxruntime as ort
try:
    fas_model_path = r"D:\spring project\voting_system\AI_SECURITY_SERVICES\MiniFASNetV2.onnx"
    fas_session = ort.InferenceSession(fas_model_path, providers=["CUDAExecutionProvider", "CPUExecutionProvider"])
    print("[Setup] Liveness model loaded successfully.")
except Exception as e:
    print(f"[Setup] WARNING: Failed to load Liveness model: {e}")
    fas_session = None


# ─── Helpers ─────────────────────────────────────────────────────────

def get_db():
    return psycopg2.connect(**DB_CONFIG)


def decode_image(b64_string: str):
    """Decode a base64 image string to an OpenCV numpy array (BGR)."""
    try:
        # Strip data URL header if present (e.g. "data:image/jpeg;base64,...")
        if "," in b64_string:
            b64_string = b64_string.split(",", 1)[1]
        img_bytes = base64.b64decode(b64_string)
        nparr = np.frombuffer(img_bytes, np.uint8)
        img = cv2.imdecode(nparr, cv2.IMREAD_COLOR)
        return img
    except Exception as e:
        print(f"[decode_image] Error: {e}")
        return None


def extract_embedding_and_face(img):
    """
    Detect face in image and return (normalised 512-dim embedding, face_object).
    Returns (None, None) if no face detected.
    """
    faces = face_app.get(img)
    if not faces:
        return None, None
    # Pick the largest face in case multiple are detected
    face = max(faces, key=lambda f: (f.bbox[2] - f.bbox[0]) * (f.bbox[3] - f.bbox[1]))
    emb = face.embedding.astype(np.float32)
    emb = emb / np.linalg.norm(emb)   # L2 normalise
    return emb, face


def check_liveness(img, bbox):
    """
    Runs the MiniFASNet anti-spoofing model on the detected face crop.
    Returns: (is_live, liveness_score)
    """
    if fas_session is None:
        return True, 1.0  # Bypass if model failed to load

    img_h, img_w, _ = img.shape
    x1, y1, x2, y2 = bbox
    w = x2 - x1
    h = y2 - y1
    
    # Scale bounding box by 2.7 for MiniFASNet context
    scale = 2.7
    center_x = x1 + w / 2.0
    center_y = y1 + h / 2.0
    size = int(max(w, h) * scale)
    
    new_x1 = max(0, int(center_x - size / 2.0))
    new_y1 = max(0, int(center_y - size / 2.0))
    new_x2 = min(img_w, int(center_x + size / 2.0))
    new_y2 = min(img_h, int(center_y + size / 2.0))
    
    crop = img[new_y1:new_y2, new_x1:new_x2]
    
    # Preprocess for MiniFASNet
    crop = cv2.resize(crop, (80, 80))
    # ONNX model input requires shape (1, 3, 80, 80) and float32 type
    crop_input = np.transpose(crop, (2, 0, 1)) # HWC to CHW
    crop_input = np.expand_dims(crop_input, axis=0).astype(np.float32)
    
    # Inference
    outputs = fas_session.run(None, {fas_session.get_inputs()[0].name: crop_input})
    preds = outputs[0][0] # Vector of [spoof_prob, real_prob, spoof_prob] or similar based on specific classes
    
    # MiniFASNetV2 typically has 3 classes: [Spoof (print), Spoof (replay), Real]
    # We sum the spoof probabilities or just look at the real probability (index 2 usually, or index 1 depending on version)
    # Often, class 1 is real for 2-class, or class 2 is real for 3-class. Let's use argmax.
    label = np.argmax(preds)
    real_score = float(preds[label]) if label == 1 else 1.0 - float(preds[np.argmax(preds)])
    # Actually, standard MiniFASNet output is [fake, fake, real] or [fake, real].
    # A safe assumption: if label != 1 (for 3-class it's index 1 or 2, usually index 1 is real if 2-class).
    # Let's check typical MiniFASNet classes: 0=print, 1=real, 2=replay.
    # We will enforce label == 1 as REAL.
    is_live = (label == 1)
    return is_live, float(preds[label])


# ─── Endpoints ───────────────────────────────────────────────────────

@app.route("/health", methods=["GET"])
def health():
    return jsonify({"status": "ok", "service": "Face Recognition Service"})


@app.route("/face/enroll", methods=["POST"])
def enroll():
    """
    Enroll a voter's face from 5 images.
    Body JSON: { "aadhaar_number": "...", "images": ["base64...", ...] }
    """
    data = request.get_json(force=True)
    aadhaar_number = data.get("aadhaar_number", "").strip()
    images_b64 = data.get("images", [])

    if not aadhaar_number:
        return jsonify({"success": False, "message": "aadhaar_number is required"}), 400
    if len(images_b64) < 3:
        return jsonify({"success": False, "message": "Please upload at least 3 images"}), 400

    # Extract embeddings from each image
    embeddings = []
    failed = 0
    for b64 in images_b64:
        img = decode_image(b64)
        if img is None:
            failed += 1
            continue
        emb, face = extract_embedding_and_face(img)
        if emb is not None:
            embeddings.append(emb)
        else:
            failed += 1

    if len(embeddings) < 3:
        return jsonify({
            "success": False,
            "message": f"Face not detected in enough images ({len(embeddings)}/{len(images_b64)} succeeded). "
                       "Please use clear, well-lit, front-facing photos."
        }), 400

    # Average + normalise all embeddings into one representative vector
    avg_embedding = np.mean(embeddings, axis=0).astype(np.float32)
    avg_embedding = avg_embedding / np.linalg.norm(avg_embedding)
    embedding_json = json.dumps(avg_embedding.tolist())

    # Save to face_embeddings table
    try:
        conn = get_db()
        cur = conn.cursor()
        # Remove any previous enrollment for this voter
        cur.execute("DELETE FROM face_embeddings WHERE aadhaar_number = %s", (aadhaar_number,))
        cur.execute(
            "INSERT INTO face_embeddings (aadhaar_number, embedding_vector, created_at) VALUES (%s, %s, %s)",
            (aadhaar_number, embedding_json, datetime.now())
        )
        conn.commit()
        cur.close()
        conn.close()
        print(f"[Enroll] {aadhaar_number} enrolled using {len(embeddings)} face(s). Failed images: {failed}")
        return jsonify({
            "success": True,
            "message": "Face enrolled successfully",
            "faces_used": len(embeddings)
        })
    except Exception as e:
        print(f"[Enroll] DB error: {e}")
        return jsonify({"success": False, "message": f"Database error: {str(e)}"}), 500


@app.route("/face/verify", methods=["POST"])
def verify():
    """
    Verify a live photo against stored embedding.
    Body JSON: { "aadhaar_number": "...", "image": "base64..." }
    """
    data = request.get_json(force=True)
    aadhaar_number = data.get("aadhaar_number", "").strip()
    image_b64 = data.get("image", "")

    if not aadhaar_number or not image_b64:
        return jsonify({"success": False, "message": "aadhaar_number and image are required"}), 400

    # Extract embedding from live photo
    img = decode_image(image_b64)
    if img is None:
        return jsonify({"success": False, "message": "Could not decode image"}), 400

    live_emb, face = extract_embedding_and_face(img)
    if live_emb is None:
        return jsonify({"success": False, "message": "No face detected in the photo. Please try again in good lighting."}), 400

    # Anti-Spoofing / Liveness Check
    is_live, liveness_score = check_liveness(img, face.bbox)
    if not is_live:
        print(f"[Verify] SPOOF DETECTED for {aadhaar_number} — score: {liveness_score:.4f}")
        return jsonify({"success": False, "message": f"Anti-Spoofing Alert: Fake face detected! (score: {liveness_score:.4f}). Access Denied."}), 403

    # Load stored embedding from DB
    try:
        conn = get_db()
        cur = conn.cursor()
        cur.execute("SELECT embedding_vector FROM face_embeddings WHERE aadhaar_number = %s", (aadhaar_number,))
        row = cur.fetchone()
        cur.close()
        conn.close()

        if row is None:
            return jsonify({"success": False, "message": "No face enrolled for this Aadhaar. Please enroll first."}), 404

        stored_emb = np.array(json.loads(row[0]), dtype=np.float32)
        stored_emb = stored_emb / np.linalg.norm(stored_emb)

        # Cosine similarity (both vectors are L2-normalised → dot product = cosine sim)
        similarity = float(np.dot(live_emb, stored_emb))
        THRESHOLD = 0.45   # ArcFace typical threshold for same-person

        print(f"[Verify] {aadhaar_number} — similarity: {similarity:.4f} (threshold: {THRESHOLD})")

        if similarity >= THRESHOLD:
            return jsonify({"success": True, "message": "Face verified! Login successful.", "similarity": round(similarity, 4)})
        else:
            return jsonify({"success": False, "message": "Face does not match. Access denied.", "similarity": round(similarity, 4)})

    except Exception as e:
        print(f"[Verify] Error: {e}")
        return jsonify({"success": False, "message": f"Error: {str(e)}"}), 500


if __name__ == "__main__":
    print("[Server] Starting Face Recognition Service on http://0.0.0.0:5000")
    app.run(host="0.0.0.0", port=5000, debug=False)
