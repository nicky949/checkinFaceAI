import { useEffect, useRef, useState } from "react";
import { useSearchParams, Link } from "react-router-dom";
import { CheckCircle2, RotateCcw, Send, UserPlus } from "lucide-react";
import WebcamCapture from "../components/WebcamCapture";
import faceApi from "../api/faceApi";

const SHOT_GUIDES = [
  "Ảnh 1/3: Nhìn thẳng vào camera",
  "Ảnh 2/3: Nghiêng nhẹ mặt sang trái",
  "Ảnh 3/3: Nghiêng nhẹ mặt sang phải",
];

export default function EnrollPage() {
  const [searchParams] = useSearchParams();
  const reEnrollUserId = searchParams.get("userId");
  const isReEnroll = Boolean(reEnrollUserId);

  const [fullName, setFullName] = useState("");
  const [consent, setConsent] = useState(false);
  const [shots, setShots] = useState([null, null, null]);
  const [submitting, setSubmitting] = useState(false);
  const [result, setResult] = useState(null);
  const [error, setError] = useState(null);

  // Giữ bản mới nhất của shots để thu hồi URL.createObjectURL khi rời trang
  const shotsRef = useRef(shots);
  shotsRef.current = shots;

  useEffect(() => {
    return () => {
      shotsRef.current.forEach((shot) => {
        if (shot?.previewUrl) URL.revokeObjectURL(shot.previewUrl);
      });
    };
  }, []);

  const capturedCount = shots.filter(Boolean).length;
  const nextEmptyIndex = shots.findIndex((s) => s === null);
  const allCaptured = capturedCount === 3;

  const handleCapture = (blob, previewUrl) => {
    if (nextEmptyIndex === -1) {
      URL.revokeObjectURL(previewUrl);
      return;
    }
    setError(null);
    setResult(null);
    setShots((prev) => {
      const updated = [...prev];
      updated[nextEmptyIndex] = { blob, previewUrl };
      return updated;
    });
  };

  const handleRemoveShot = (index) => {
    setShots((prev) => {
      const updated = [...prev];
      if (updated[index]?.previewUrl) {
        URL.revokeObjectURL(updated[index].previewUrl);
      }
      updated[index] = null;
      return updated;
    });
  };

  const resetAllShots = () => {
    shots.forEach((s) => {
      if (s?.previewUrl) URL.revokeObjectURL(s.previewUrl);
    });
    setShots([null, null, null]);
  };

  const canSubmit =
    (isReEnroll || fullName.trim().length > 0) &&
    consent &&
    allCaptured &&
    !submitting;

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!canSubmit) return;

    setSubmitting(true);
    setError(null);
    setResult(null);

    try {
      const blobs = shots.map((s) => s.blob);
      const res = isReEnroll
        ? await faceApi.reEnrollUser(reEnrollUserId, blobs)
        : await faceApi.enrollNewUser(fullName.trim(), blobs);

      setResult(res.data);
      resetAllShots();
      if (!isReEnroll) {
        setFullName("");
        setConsent(false);
      }
    } catch (err) {
      setError(err);
    } finally {
      setSubmitting(false);
    }
  };

  const currentGuide =
    nextEmptyIndex !== -1
      ? SHOT_GUIDES[nextEmptyIndex]
      : "Đã chụp đủ 3/3 ảnh! Bạn có thể kiểm tra preview hoặc bấm Hoàn tất đăng ký.";

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 20 }}>
      <div className="card">
        <div style={{ display: "flex", alignItems: "center", gap: 10, marginBottom: 6 }}>
          <UserPlus size={22} color="var(--primary)" />
          <h2>
            {isReEnroll
              ? `Đăng ký lại khuôn mặt (User ID: ${reEnrollUserId})`
              : "Đăng ký Người dùng & Khuôn mặt"}
          </h2>
        </div>
        <p style={{ color: "var(--muted)", fontSize: "0.92rem" }}>
          Chụp đủ 3 ảnh khuôn mặt rõ nét để hệ thống trích xuất vector đặc trưng trung bình (512 chiều).
        </p>
      </div>

      {result && (
        <div className="alert alert-success" style={{ display: "flex", flexDirection: "column", gap: 6 }}>
          <div style={{ display: "flex", alignItems: "center", gap: 8, fontWeight: 700 }}>
            <CheckCircle2 size={20} />
            <span>{isReEnroll ? "Đăng ký lại khuôn mặt thành công!" : "Đăng ký người dùng thành công!"}</span>
          </div>
          <div>
            Họ tên: <strong>{result.fullName}</strong> — Mã người dùng:{" "}
            <strong style={{ fontSize: "1.05rem" }}>{result.userCode}</strong>
          </div>
          <div style={{ marginTop: 4 }}>
            <Link to="/check-in" style={{ color: "#166534", fontWeight: 600 }}>
              → Đi tới trang Check-in ngay
            </Link>
          </div>
        </div>
      )}

      {error && (
        <div className="alert alert-danger">
          <strong>Đăng ký thất bại ({error.errorCode}):</strong> {error.message}
        </div>
      )}

      <form onSubmit={handleSubmit} style={{ display: "grid", gridTemplateColumns: "1.2fr 1fr", gap: 20 }}>
        {/* Cột trái: Camera chụp 3 ảnh */}
        <div className="card">
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 12 }}>
            <strong>Bước chụp ảnh ({capturedCount}/3)</strong>
            <span className={`badge ${allCaptured ? "badge-success" : "badge-info"}`}>
              {allCaptured ? "Đã đủ 3 ảnh" : `Đang chụp ảnh ${nextEmptyIndex + 1}/3`}
            </span>
          </div>

          {/* Thanh tiến trình 0/3 -> 3/3 */}
          <div style={{ height: 8, background: "#e2e8f0", borderRadius: 999, marginBottom: 16, overflow: "hidden" }}>
            <div
              style={{
                width: `${(capturedCount / 3) * 100}%`,
                height: "100%",
                background: allCaptured ? "var(--success)" : "var(--primary)",
                transition: "width 0.25s",
              }}
            />
          </div>

          <WebcamCapture
            onCapture={handleCapture}
            captureLabel={allCaptured ? "Đã chụp đủ 3/3 ảnh" : `Chụp ảnh ${nextEmptyIndex + 1}/3`}
            disabled={allCaptured || submitting}
            guideText={currentGuide}
          />
        </div>

        {/* Cột phải: Thông tin đăng ký + 3 ô ảnh preview */}
        <div className="card" style={{ display: "flex", flexDirection: "column", gap: 16 }}>
          {!isReEnroll && (
            <div style={{ display: "flex", flexDirection: "column", gap: 6 }}>
              <label htmlFor="fullName" style={{ fontWeight: 600, fontSize: "0.92rem" }}>
                Họ và tên <span style={{ color: "var(--danger)" }}>*</span>
              </label>
              <input
                id="fullName"
                type="text"
                className="input"
                placeholder="Ví dụ: Nguyễn Văn An"
                maxLength={120}
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                disabled={submitting}
              />
            </div>
          )}

          <div>
            <div style={{ fontWeight: 600, fontSize: "0.92rem", marginBottom: 8 }}>
              Ảnh đã chụp (3 ảnh)
            </div>
            <div style={{ display: "grid", gridTemplateColumns: "repeat(3, 1fr)", gap: 10 }}>
              {shots.map((shot, idx) => (
                <div
                  key={idx}
                  style={{
                    border: "1px dashed var(--border)",
                    borderRadius: 8,
                    padding: 6,
                    textAlign: "center",
                    background: "#f8fafc",
                  }}
                >
                  <div style={{ fontSize: "0.78rem", color: "var(--muted)", marginBottom: 4 }}>
                    Ảnh {idx + 1}
                  </div>
                  {shot ? (
                    <>
                      <img
                        src={shot.previewUrl}
                        alt={`Ảnh ${idx + 1}`}
                        style={{
                          width: "100%",
                          aspectRatio: "4 / 3",
                          objectFit: "cover",
                          borderRadius: 6,
                          display: "block",
                        }}
                      />
                      <button
                        type="button"
                        className="btn btn-outline"
                        style={{ width: "100%", marginTop: 6, padding: "4px 6px", fontSize: "0.78rem" }}
                        onClick={() => handleRemoveShot(idx)}
                        disabled={submitting}
                      >
                        <RotateCcw size={13} /> Chụp lại
                      </button>
                    </>
                  ) : (
                    <div
                      style={{
                        width: "100%",
                        aspectRatio: "4 / 3",
                        display: "flex",
                        alignItems: "center",
                        justifyContent: "center",
                        color: "#94a3b8",
                        fontSize: "0.8rem",
                      }}
                    >
                      Chưa chụp
                    </div>
                  )}
                </div>
              ))}
            </div>
          </div>

          <label style={{ display: "flex", alignItems: "flex-start", gap: 8, fontSize: "0.86rem", color: "var(--muted)", cursor: "pointer" }}>
            <input
              type="checkbox"
              checked={consent}
              onChange={(e) => setConsent(e.target.checked)}
              disabled={submitting}
              style={{ marginTop: 3 }}
            />
            <span>
              Tôi đồng ý cho hệ thống trích xuất và lưu trữ vector đặc trưng khuôn mặt (512 chiều) phục vụ điểm danh.{" "}
              <strong>Hệ thống không lưu trữ ảnh khuôn mặt gốc.</strong>
            </span>
          </label>

          <button type="submit" className="btn btn-primary" disabled={!canSubmit} style={{ marginTop: "auto" }}>
            <Send size={16} />
            {submitting ? "Đang xử lý AI & Đăng ký..." : "Hoàn tất đăng ký"}
          </button>
        </div>
      </form>
    </div>
  );
}