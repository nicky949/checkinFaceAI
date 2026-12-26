import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { Users, ScanFace, LogIn, LogOut, UserPlus, RefreshCw } from "lucide-react";
import statsApi from "../api/statsApi";

function formatShortDate(dateStr) {
  if (!dateStr) return "";
  const parts = dateStr.split("-");
  return parts.length === 3 ? `${parts[2]}/${parts[1]}` : dateStr;
}

function formatDateTime(isoString) {
  if (!isoString) return "-";
  return new Date(isoString).toLocaleString("vi-VN");
}

export default function DashboardPage() {
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const loadStats = async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await statsApi.getDashboardStats();
      setStats(res.data);
    } catch (err) {
      setError(err.message || "Không thể tải dữ liệu Dashboard.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadStats();
  }, []);

  const kpiCards = [
    { label: "Tổng người dùng", value: stats?.totalUsers ?? 0, icon: Users, color: "#0f172a" },
    { label: "Đã đăng ký khuôn mặt", value: stats?.usersWithFace ?? 0, icon: ScanFace, color: "#7c3aed" },
    { label: "Lượt Check-in hôm nay", value: stats?.todayCheckIns ?? 0, icon: LogIn, color: "var(--success)" },
    { label: "Lượt Check-out hôm nay", value: stats?.todayCheckOuts ?? 0, icon: LogOut, color: "var(--primary)" },
  ];

  const last7Days = stats?.last7Days || [];
  const maxBarValue = Math.max(
    1,
    ...last7Days.flatMap((d) => [d.checkIns || 0, d.checkOuts || 0])
  );
  const recentLogs = stats?.recentLogs || [];

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 20 }}>
      {/* Tiêu đề & Nút thao tác nhanh */}
      <div className="card" style={{ display: "flex", flexWrap: "wrap", justifyContent: "space-between", alignItems: "center", gap: 12 }}>
        <div>
          <h2>Dashboard Thống kê</h2>
          <p style={{ color: "var(--muted)", fontSize: "0.9rem" }}>
            Tổng quan tình hình đăng ký khuôn mặt và điểm danh hôm nay.
          </p>
        </div>
        <div style={{ display: "flex", flexWrap: "wrap", gap: 10 }}>
          <Link to="/check-in" className="btn btn-success" style={{ textDecoration: "none" }}>
            <LogIn size={16} /> Check-in ngay
          </Link>
          <Link to="/check-out" className="btn btn-primary" style={{ textDecoration: "none" }}>
            <LogOut size={16} /> Check-out ngay
          </Link>
          <Link to="/enroll" className="btn btn-outline" style={{ textDecoration: "none" }}>
            <UserPlus size={16} /> Đăng ký khuôn mặt
          </Link>
          <button type="button" className="btn btn-outline" onClick={loadStats} disabled={loading}>
            <RefreshCw size={15} /> Làm mới
          </button>
        </div>
      </div>

      {error && <div className="alert alert-warning">{error}</div>}

      {/* 4 thẻ KPI */}
      <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(210px, 1fr))", gap: 16 }}>
        {kpiCards.map(({ label, value, icon: Icon, color }) => (
          <div key={label} className="card" style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
            <div>
              <div style={{ fontSize: "0.85rem", color: "var(--muted)", marginBottom: 6 }}>{label}</div>
              <div style={{ fontSize: "1.8rem", fontWeight: 700, color }}>
                {loading && !stats ? "..." : value}
              </div>
            </div>
            <Icon size={30} color={color} style={{ opacity: 0.85 }} />
          </div>
        ))}
      </div>

      {/* Biểu đồ cột 7 ngày gần nhất */}
      <div className="card">
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 16 }}>
          <h3>Xu hướng điểm danh 7 ngày gần nhất</h3>
          <div style={{ display: "flex", gap: 14, fontSize: "0.85rem" }}>
            <span style={{ display: "inline-flex", alignItems: "center", gap: 6 }}>
              <span style={{ width: 12, height: 12, borderRadius: 3, background: "var(--success)", display: "inline-block" }} />
              Check-in
            </span>
            <span style={{ display: "inline-flex", alignItems: "center", gap: 6 }}>
              <span style={{ width: 12, height: 12, borderRadius: 3, background: "var(--primary)", display: "inline-block" }} />
              Check-out
            </span>
          </div>
        </div>

        {last7Days.length === 0 ? (
          <p style={{ color: "var(--muted)", textAlign: "center", padding: 24 }}>
            Chưa có dữ liệu biểu đồ.
          </p>
        ) : (
          <div style={{ display: "grid", gridTemplateColumns: `repeat(${last7Days.length}, 1fr)`, gap: 12, alignItems: "end", height: 180, paddingTop: 12 }}>
            {last7Days.map((day) => {
              const inHeight = Math.round(((day.checkIns || 0) / maxBarValue) * 120);
              const outHeight = Math.round(((day.checkOuts || 0) / maxBarValue) * 120);
              return (
                <div key={day.date} style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 8 }}>
                  <div style={{ display: "flex", alignItems: "flex-end", gap: 6, height: 130 }}>
                    <div style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 4 }}>
                      <span style={{ fontSize: "0.75rem", color: "var(--muted)" }}>{day.checkIns}</span>
                      <div style={{ width: 18, height: Math.max(4, inHeight), background: "var(--success)", borderRadius: "4px 4px 0 0" }} />
                    </div>
                    <div style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 4 }}>
                      <span style={{ fontSize: "0.75rem", color: "var(--muted)" }}>{day.checkOuts}</span>
                      <div style={{ width: 18, height: Math.max(4, outHeight), background: "var(--primary)", borderRadius: "4px 4px 0 0" }} />
                    </div>
                  </div>
                  <span style={{ fontSize: "0.8rem", fontWeight: 600, color: "var(--muted)" }}>
                    {formatShortDate(day.date)}
                  </span>
                </div>
              );
            })}
          </div>
        )}
      </div>

      {/* Bảng 10 lượt điểm danh gần nhất */}
      <div className="card">
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 14 }}>
          <h3>10 lượt điểm danh gần nhất</h3>
          <Link to="/history" style={{ fontSize: "0.88rem", color: "var(--primary)", fontWeight: 600, textDecoration: "none" }}>
            Xem tất cả →
          </Link>
        </div>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Họ tên</th>
                <th>Mã người dùng</th>
                <th>Hành động</th>
                <th>Độ tương đồng</th>
                <th>Thời gian</th>
              </tr>
            </thead>
            <tbody>
              {recentLogs.length === 0 ? (
                <tr>
                  <td colSpan={5} style={{ textAlign: "center", color: "var(--muted)", padding: 24 }}>
                    Chưa có lượt điểm danh nào.
                  </td>
                </tr>
              ) : (
                recentLogs.map((item) => (
                  <tr key={item.id}>
                    <td style={{ fontWeight: 600 }}>{item.fullName}</td>
                    <td>{item.userCode}</td>
                    <td>
                      <span className={`badge ${item.action === "CHECK_IN" ? "badge-success" : "badge-info"}`}>
                        {item.action}
                      </span>
                    </td>
                    <td>{(Number(item.simScore) * 100).toFixed(2)}%</td>
                    <td>{formatDateTime(item.loggedAt)}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}