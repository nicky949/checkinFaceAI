import { useEffect, useState } from "react";
import { X } from "lucide-react";
import attendanceApi from "../api/attendanceApi";

function formatDateTime(isoString) {
  if (!isoString) return "-";
  return new Date(isoString).toLocaleString("vi-VN");
}

export default function AttendanceDetailModal({ logId, onClose }) {
  const [detail, setDetail] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    if (!logId) return;
    let cancelled = false;

    async function fetchDetail() {
      setLoading(true);
      setError(null);
      try {
        const res = await attendanceApi.getDetail(logId);
        if (!cancelled) setDetail(res.data);
      } catch (err) {
        if (!cancelled) setError(err.message || "Không thể tải chi tiết bản ghi.");
      } finally {
        if (!cancelled) setLoading(false);
      }
    }

    fetchDetail();
    return () => {
      cancelled = true;
    };
  }, [logId]);

  if (!logId) return null;

  const currentLog = detail?.log;
  const sameDayLogs = detail?.sameDayLogs || [];

  return (
    <div
      onClick={onClose}
      style={{
        position: "fixed",
        inset: 0,
        background: "rgba(15, 23, 42, 0.55)",
        display: "flex",
        alignItems: "center",
        justifyContent: "center",
        padding: 16,
        zIndex: 1000,
      }}
    >
      <div
        className="card"
        onClick={(e) => e.stopPropagation()}
        style={{ width: "100%", maxWidth: 620, maxHeight: "85vh", overflowY: "auto" }}
      >
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 16 }}>
          <h3>Chi tiết Bản ghi Điểm danh #{logId}</h3>
          <button type="button" className="btn btn-outline" style={{ padding: 6 }} onClick={onClose}>
            <X size={18} />
          </button>
        </div>

        {loading && <p style={{ color: "var(--muted)" }}>Đang tải chi tiết...</p>}
        {error && <div className="alert alert-danger">{error}</div>}

        {!loading && currentLog && (
          <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
            <div
              style={{
                display: "grid",
                gridTemplateColumns: "1fr 1fr",
                gap: 10,
                padding: 14,
                background: "#f8fafc",
                borderRadius: 8,
                fontSize: "0.92rem",
              }}
            >
              <div>Họ và tên: <strong>{currentLog.fullName}</strong></div>
              <div>Mã người dùng: <strong>{currentLog.userCode}</strong></div>
              <div>
                Hành động:{" "}
                <span className={`badge ${currentLog.action === "CHECK_IN" ? "badge-success" : "badge-info"}`}>
                  {currentLog.action}
                </span>
              </div>
              <div>
                Điểm khớp (sim_score):{" "}
                <strong>{(Number(currentLog.simScore) * 100).toFixed(2)}%</strong>
              </div>
              <div>
                Anti-Spoof (liveness_score):{" "}
                <strong>
                  {currentLog.livenessScore !== null && currentLog.livenessScore !== undefined
                    ? `${(Number(currentLog.livenessScore) * 100).toFixed(2)}%`
                    : "Chưa bật"}
                </strong>
              </div>
              <div>Thời gian: <strong>{formatDateTime(currentLog.loggedAt)}</strong></div>
            </div>

            <div>
              <h4 style={{ marginBottom: 8 }}>Các lượt điểm danh cùng ngày ({sameDayLogs.length})</h4>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>ID</th>
                      <th>Hành động</th>
                      <th>Độ tương đồng</th>
                      <th>Thời gian</th>
                    </tr>
                  </thead>
                  <tbody>
                    {sameDayLogs.map((item) => (
                      <tr
                        key={item.id}
                        style={{
                          background: item.id === currentLog.id ? "#eff6ff" : "transparent",
                        }}
                      >
                        <td>#{item.id}</td>
                        <td>
                          <span className={`badge ${item.action === "CHECK_IN" ? "badge-success" : "badge-info"}`}>
                            {item.action}
                          </span>
                        </td>
                        <td>{(Number(item.simScore) * 100).toFixed(2)}%</td>
                        <td>{formatDateTime(item.loggedAt)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}