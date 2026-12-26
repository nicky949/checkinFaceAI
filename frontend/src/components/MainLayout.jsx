import { useEffect, useState } from "react";
import { NavLink, Outlet } from "react-router-dom";
import {
  LayoutDashboard,
  LogIn,
  LogOut,
  UserPlus,
  History,
  Users,
  ScanFace,
  RefreshCw,
} from "lucide-react";
import statsApi from "../api/statsApi";

const NAV_ITEMS = [
  { to: "/", label: "Dashboard", icon: LayoutDashboard, end: true },
  { to: "/check-in", label: "Check-in", icon: LogIn },
  { to: "/check-out", label: "Check-out", icon: LogOut },
  { to: "/enroll", label: "Đăng ký khuôn mặt", icon: UserPlus },
  { to: "/history", label: "Lịch sử điểm danh", icon: History },
  { to: "/users", label: "Quản lý người dùng", icon: Users },
];

export default function MainLayout() {
  const [health, setHealth] = useState(null);
  const [checking, setChecking] = useState(false);

  const fetchHealth = async () => {
    setChecking(true);
    try {
      const res = await statsApi.getSystemHealth();
      setHealth(res.data);
    } catch {
      setHealth({ backend: "DOWN", database: "DOWN", aiService: "DOWN" });
    } finally {
      setChecking(false);
    }
  };

  useEffect(() => {
    fetchHealth();
  }, []);

  const renderStatusBadge = () => {
    if (!health) {
      return <span className="badge badge-neutral">Đang kiểm tra hệ thống...</span>;
    }
    if (health.backend === "UP" && health.database === "UP" && health.aiService === "UP") {
      return <span className="badge badge-success">● Hệ thống sẵn sàng (AI UP)</span>;
    }
    if (health.backend === "UP" && health.aiService !== "UP") {
      return <span className="badge badge-warning">● Dịch vụ AI đang tắt</span>;
    }
    return <span className="badge badge-danger">● Chưa kết nối Backend</span>;
  };

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="sidebar-brand">
          <ScanFace size={24} />
          <span>Face Attendance</span>
        </div>
        <nav className="nav-list">
          {NAV_ITEMS.map(({ to, label, icon: Icon, end }) => (
            <NavLink
              key={to}
              to={to}
              end={end}
              className={({ isActive }) => `nav-item${isActive ? " active" : ""}`}
            >
              <Icon size={18} />
              <span>{label}</span>
            </NavLink>
          ))}
        </nav>
      </aside>

      <div className="main-area">
        <header className="topbar">
          <div className="topbar-title">Hệ thống Điểm danh Khuôn mặt AI</div>
          <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
            {renderStatusBadge()}
            <button
              type="button"
              className="btn btn-outline"
              style={{ padding: "6px 10px" }}
              onClick={fetchHealth}
              disabled={checking}
              title="Kiểm tra lại trạng thái hệ thống"
            >
              <RefreshCw size={15} />
            </button>
          </div>
        </header>

        <main className="page-content">
          <Outlet />
        </main>
      </div>
    </div>
  );
}