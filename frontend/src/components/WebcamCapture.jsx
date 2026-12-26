import { useEffect, useRef, useState } from "react";
import { Camera, RefreshCw, AlertCircle } from "lucide-react";

export default function WebcamCapture({
  onCapture,
  captureLabel = "Chụp ảnh",
  disabled = false,
  guideText = "Đặt khuôn mặt vào giữa khung hình, đủ ánh sáng và chỉ 1 người.",
}) {
  const videoRef = useRef(null);
  const canvasRef = useRef(null);
  const streamRef = useRef(null);

  const [status, setStatus] = useState("loading"); // loading | ready | error
  const [errorMessage, setErrorMessage] = useState("");
  const [retryKey, setRetryKey] = useState(0);

  const stopCamera = () => {
    if (streamRef.current) {
      streamRef.current.getTracks().forEach((track) => track.stop());
      streamRef.current = null;
    }
    if (videoRef.current) {
      videoRef.current.srcObject = null;
    }
  };

  useEffect(() => {
    let cancelled = false;

    async function startCamera() {
      setStatus("loading");
      setErrorMessage("");

      if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
        setStatus("error");
        setErrorMessage(
          "Trình duyệt không hỗ trợ mở camera. Hãy dùng Chrome/Edge trên localhost hoặc HTTPS."
        );
        return;
      }

      try {
        const mediaStream = await navigator.mediaDevices.getUserMedia({
          video: { width: { ideal: 640 }, height: { ideal: 480 }, facingMode: "user" },
          audio: false,
        });

        // Nếu người dùng đã rời trang trong lúc chờ mở camera -> tắt ngay lập tức
        if (cancelled) {
          mediaStream.getTracks().forEach((track) => track.stop());
          return;
        }

        streamRef.current = mediaStream;
        if (videoRef.current) {
          videoRef.current.srcObject = mediaStream;
          await videoRef.current.play();
        }
        setStatus("ready");
      } catch (err) {
        if (cancelled) return;
        setStatus("error");

        if (err.name === "NotAllowedError" || err.name === "PermissionDeniedError") {
          setErrorMessage(
            "Bạn đã từ chối quyền truy cập camera. Hãy bấm biểu tượng ổ khóa/camera trên thanh địa chỉ trình duyệt để cấp quyền rồi thử lại."
          );
        } else if (err.name === "NotFoundError" || err.name === "DevicesNotFoundError") {
          setErrorMessage("Không tìm thấy thiết bị webcam trên máy tính của bạn.");
        } else {
          setErrorMessage(`Không thể khởi động camera: ${err.message || "Lỗi không xác định"}`);
        }
      }
    }

    startCamera();

    // Cleanup tự động chạy khi component unmount (rời trang) -> tắt đèn webcam 100%
    return () => {
      cancelled = true;
      stopCamera();
    };
  }, [retryKey]);

  const handleCapture = () => {
    if (status !== "ready" || disabled || !videoRef.current || !canvasRef.current) {
      return;
    }

    const video = videoRef.current;
    const canvas = canvasRef.current;
    const width = video.videoWidth || 640;
    const height = video.videoHeight || 480;

    canvas.width = width;
    canvas.height = height;

    const ctx = canvas.getContext("2d");
    ctx.drawImage(video, 0, 0, width, height);

    canvas.toBlob(
      (blob) => {
        if (!blob) return;
        const previewUrl = URL.createObjectURL(blob);
        if (onCapture) {
          onCapture(blob, previewUrl);
        }
      },
      "image/jpeg",
      0.85
    );
  };

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 12 }}>
      <div
        style={{
          position: "relative",
          width: "100%",
          maxWidth: 520,
          aspectRatio: "4 / 3",
          background: "#0f172a",
          borderRadius: 12,
          overflow: "hidden",
          margin: "0 auto",
        }}
      >
        <video
          ref={videoRef}
          playsInline
          muted
          style={{
            width: "100%",
            height: "100%",
            objectFit: "cover",
            display: status === "ready" ? "block" : "none",
            transform: "scaleX(-1)",
          }}
        />

        {/* Khung oval dẫn hướng đặt mặt vào giữa */}
        {status === "ready" && (
          <div
            style={{
              position: "absolute",
              inset: 0,
              pointerEvents: "none",
              display: "flex",
              alignItems: "center",
              justifyContent: "center",
            }}
          >
            <div
              style={{
                width: "46%",
                height: "68%",
                border: "3px dashed rgba(255, 255, 255, 0.85)",
                borderRadius: "50%",
                boxShadow: "0 0 0 9999px rgba(15, 23, 42, 0.25)",
              }}
            />
          </div>
        )}

        {status === "loading" && (
          <div
            style={{
              position: "absolute",
              inset: 0,
              display: "flex",
              alignItems: "center",
              justifyContent: "center",
              color: "#e2e8f0",
              fontSize: "0.95rem",
            }}
          >
            Đang mở camera...
          </div>
        )}

        {status === "error" && (
          <div
            style={{
              position: "absolute",
              inset: 0,
              display: "flex",
              flexDirection: "column",
              alignItems: "center",
              justifyContent: "center",
              padding: 20,
              textAlign: "center",
              color: "#fecaca",
              gap: 12,
            }}
          >
            <AlertCircle size={36} />
            <p style={{ fontSize: "0.92rem" }}>{errorMessage}</p>
            <button
              type="button"
              className="btn btn-outline"
              onClick={() => setRetryKey((k) => k + 1)}
            >
              <RefreshCw size={16} /> Thử mở lại camera
            </button>
          </div>
        )}
      </div>

      {/* Canvas ẩn dùng để xuất ảnh JPEG 0.85 */}
      <canvas ref={canvasRef} style={{ display: "none" }} />

      <p style={{ textAlign: "center", fontSize: "0.88rem", color: "var(--muted)" }}>
        {guideText}
      </p>

      <div style={{ display: "flex", justifyContent: "center" }}>
        <button
          type="button"
          className="btn btn-primary"
          onClick={handleCapture}
          disabled={status !== "ready" || disabled}
        >
          <Camera size={18} />
          {captureLabel}
        </button>
      </div>
    </div>
  );
}