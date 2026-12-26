import { useEffect, useRef, useState } from "react";
import { CheckCircle2, LogIn, LogOut, RotateCcw, Send, AlertTriangle } from "lucide-react";
import WebcamCapture from "./WebcamCapture";
import attendanceApi from "../api/attendanceApi";

const ERROR_HINTS = {
  FACE_NOT_RECOGNIZED: "Khuôn mặt không khớp với dữ liệu đã đăng ký. Vui lòng thử lại ở nơi đủ sáng.",
  NO_FACE_DETECTED: "Không phát hiện khuôn mặt rõ nét. Hãy nhìn thẳng vào giữa khung hình.",
  MULTIPLE_FACES_DETECTED: "Có nhiều hơn 1 người trong khung hình. Vui lòng chỉ đứng 1 mình trước camera.",
  ALREADY_CHECKED_IN: "Bạn đã Check-in hôm nay rồi. Nếu muốn ra về hãy chuyển sang trang Check-out.",
  NOT_CHECKED_IN_YET: "Bạn chưa Check-in hôm nay nên chưa thể Check-out.",
  COOLDOWN_ACTIVE: "Bạn vừa điểm danh gần đây, vui lòng đợi hết thời gian chờ.",
  AI_SERVICE_UNAVAILABLE: "Dịch vụ AI đang tạm gián đoạn. Vui lòng thử lại sau.",
};

function formatDateTime(isoString) {
  if (!isoString) return "-";
  const date = new Date(isoString);
  return date.toLocaleString("vi-VN");
}

export default function AttendanceCaptureView({ mode = "CHECK_IN" }) {
  const isCheckIn = mode === "CHECK_IN";
  const accentColor = isCheckIn ? "var(--success)" : "var(--primary)";
  const actionLabel = isCheckIn ? "Check-in" : "Check-out";
  const Icon = isCheckIn ? LogIn : LogOut;

  const [captured, setCaptured] = useState(null); // { blob, previewUrl }
  const [submitting, setSubmitting] = useState(false);
  const [result, setResult] = useState(null);
  const [error, setError] = useState(null);

  const capturedRef = useRef(captured);
  capturedRef.current = captured;

  useEffect(() => {
    return () => {
      if (capturedRef.current?.previewUrl) {
        URL.revokeObjectURL(capturedRef.current.previewUrl);
      }
    };
  }, []);

  const clearCaptured = () => {
    if (captured?.previewUrl) {
      URL.revokeObjectURL(captured.previewUrl);
    }
    setCaptured(null);
  };

  const handleCapture = (blob, previewUrl) => {
    clearCaptured();
    setError(null);
    setResult(null);
    setCaptured({ blob, previewUrl });
  };

  const handleSubmit = async () => {
    if (!captured || submitting) return;

    setSubmitting(true);
    setError(null);
    setResult(null);

    try {
      const res = isCheckIn
        ? await attendanceApi.checkIn(captured.blob)
        : await attendanceApi.checkOut(captured.blob);

      setResult(res.data);
      clearCaptured();
    } catch (err) {
      setError(err);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 20, maxWidth: 720, margin: "0 auto" }}>
      <div className="card" style={{ borderTop: `4px solid ${accentColor}` }}>
        <div style={{ display: "flex", alignItems: "center", gap: 10, marginBottom: 6 }}>
          <Icon size={24} color={accentColor} />
          <h2>{actionLabel} bằng Khuôn mặt</h2>
        </div>
        <p style={{ color: "var(--muted)", fontSize: "0.92rem" }}>
          Chụp 1 ảnh rõ nét khuôn mặt. Hệ thống AI sẽ tự động nhận diện danh tính và ghi nhận thời gian {actionLabel}.
        </p>
      </div>

      {result && (
        <div className="alert alert-success" style={{ display: "flex", flexDirection: "column", gap: 8 }}>
          <div style={{ display: "flex", alignItems: "center", gap: 8, fontWeight: 700, fontSize: "1.02rem" }}>
            <CheckCircle2 size={20} />
            <span>{actionLabel} thành công!</span>
          </div>
          <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 6, fontSize: "0.92rem" }}>
            <div>Họ và tên: <strong>{result.fullName}</strong></div>
            <div>Mã người dùng: <strong>{result.userCode}</strong></div>
            <div>Hành động: <strong>{result.action}</strong></div>
            <div>Độ tương đồng: <strong>{(Number(result.simScore) * 100).toFixed(2)}%</strong></div>
            <div style={{ gridColumn: "1 / -1" }}>
              Thời gian: <strong>{formatDateTime(result.loggedAt)}</strong>
            </div>
          </div>
        </div>
      )}

      {error && (
        <div className="alert alert-danger" style={{ display: "flex", flexDirection: "column", gap: 4 }}>
          <div style={{ display: "flex", alignItems: "center", gap: 8, fontWeight: 700 }}>
            <AlertTriangle size={18} />
            <span>{actionLabel} không thành công ({error.errorCode})</span>
          </div>
          <div>{error.message || ERROR_HINTS[error.errorCode] || "Đã xảy ra lỗi không xác định."}</div>
        </div>
      )}

      <div className="card">
        {!captured ? (
          <WebcamCapture
            onCapture={handleCapture}
            captureLabel={`Chụp ảnh ${actionLabel}`}
            disabled={submitting}
          />
        ) : (
          <div style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 16 }}>
            <img
              src={captured.previewUrl}
              alt="Ảnh xem trước"
              style={{
                width: "100%",
                maxWidth: 520,
                aspectRatio: "4 / 3",
                objectFit: "cover",
                borderRadius: 12,
                border: "2px solid var(--border)",
              }}
            />
            <div style={{ display: "flex", gap: 12 }}>
              <button
                type="button"
                className="btn btn-outline"
                onClick={clearCaptured}
                disabled={submitting}
              >
                <RotateCcw size={16} /> Chụp lại
              </button>
              <button
                type="button"
                className={`btn ${isCheckIn ? "btn-success" : "btn-primary"}`}
                onClick={handleSubmit}
                disabled={submitting}
              >
                <Send size={16} />
                {submitting ? "Đang nhận diện..." : `Xác nhận ${actionLabel}`}
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}