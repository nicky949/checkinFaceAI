import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import {
  Search,
  RotateCcw,
  UserPlus,
  Trash2,
  ScanFace,
  UserX,
  ChevronLeft,
  ChevronRight,
} from "lucide-react";
import userApi from "../api/userApi";

const TODAY_STATUS_BADGE = {
  CHECKED_IN: { label: "Đã Check-in", cls: "badge-success" },
  CHECKED_OUT: { label: "Đã Check-out", cls: "badge-info" },
  NOT_CHECKED_IN: { label: "Chưa điểm danh", cls: "badge-neutral" },
};

function formatDate(isoString) {
  if (!isoString) return "-";
  return new Date(isoString).toLocaleString("vi-VN");
}

export default function UserManagementPage() {
  const navigate = useNavigate();

  const [keyword, setKeyword] = useState("");
  const [hasFace, setHasFace] = useState("");
  const [applied, setApplied] = useState({ keyword: "", hasFace: "" });
  const [page, setPage] = useState(0);
  const [refreshTick, setRefreshTick] = useState(0);
  const pageSize = 10;

  const [pageData, setPageData] = useState({
    items: [],
    page: 0,
    size: pageSize,
    totalElements: 0,
    totalPages: 0,
  });
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState(null);
  const [banner, setBanner] = useState(null); // { type: "success"|"danger"|"warning", text }

  useEffect(() => {
    let cancelled = false;

    async function fetchUsers() {
      setLoading(true);
      try {
        const params = { page, size: pageSize };
        if (applied.keyword) params.keyword = applied.keyword;
        if (applied.hasFace !== "") params.hasFace = applied.hasFace === "true";

        const res = await userApi.getUsers(params);
        if (!cancelled && res.data) {
          setPageData(res.data);
        }
      } catch (err) {
        if (!cancelled) {
          setBanner({ type: "danger", text: err.message || "Không thể tải danh sách người dùng." });
        }
      } finally {
        if (!cancelled) setLoading(false);
      }
    }

    fetchUsers();
    return () => {
      cancelled = true;
    };
  }, [applied, page, refreshTick]);

  const handleSearch = (e) => {
    e.preventDefault();
    setPage(0);
    setApplied({ keyword: keyword.trim(), hasFace });
  };

  const handleReset = () => {
    setKeyword("");
    setHasFace("");
    setApplied({ keyword: "", hasFace: "" });
    setPage(0);
  };

  const handleDeleteFace = async (user) => {
    const ok = window.confirm(
      `Bạn có chắc muốn xóa dữ liệu khuôn mặt của "${user.fullName}" (${user.userCode})?\n` +
        "Lịch sử điểm danh cũ vẫn được giữ nguyên và người dùng có thể đăng ký lại khuôn mặt."
    );
    if (!ok) return;

    setBusyId(user.id);
    setBanner(null);
    try {
      await userApi.deleteUserFace(user.id);
      setBanner({
        type: "success",
        text: `Đã xóa dữ liệu khuôn mặt của ${user.fullName} (${user.userCode}).`,
      });
      setRefreshTick((t) => t + 1);
    } catch (err) {
      setBanner({ type: "danger", text: err.message || "Không thể xóa dữ liệu khuôn mặt." });
    } finally {
      setBusyId(null);
    }
  };

  const handleDeleteUser = async (user) => {
    const ok = window.confirm(
      `Bạn có chắc muốn xóa vĩnh viễn người dùng "${user.fullName}" (${user.userCode})?`
    );
    if (!ok) return;

    setBusyId(user.id);
    setBanner(null);
    try {
      await userApi.deleteUser(user.id);
      setBanner({
        type: "success",
        text: `Đã xóa người dùng ${user.fullName} (${user.userCode}).`,
      });
      setRefreshTick((t) => t + 1);
    } catch (err) {
      if (err.errorCode === "USER_HAS_ATTENDANCE_LOGS") {
        setBanner({
          type: "warning",
          text: `Không thể xóa người dùng ${user.fullName} vì đã phát sinh lịch sử điểm danh. Hãy dùng chức năng "Xóa khuôn mặt" để vô hiệu hóa điểm danh mà vẫn bảo toàn lịch sử.`,
        });
      } else {
        setBanner({ type: "danger", text: err.message || "Không thể xóa người dùng." });
      }
    } finally {
      setBusyId(null);
    }
  };

  const items = pageData.items || [];

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 20 }}>
      <div className="card" style={{ display: "flex", flexWrap: "wrap", justifyContent: "space-between", alignItems: "center", gap: 12 }}>
        <div>
          <h2>Quản lý Người dùng & Khuôn mặt</h2>
          <p style={{ color: "var(--muted)", fontSize: "0.92rem" }}>
            Tìm kiếm người dùng, quản lý trạng thái khuôn mặt, xóa mặt để đăng ký lại hoặc xóa người dùng chưa có lịch sử.
          </p>
        </div>
        <Link to="/enroll" className="btn btn-primary" style={{ textDecoration: "none" }}>
          <UserPlus size={16} /> Đăng ký người dùng mới
        </Link>
      </div>

      {/* Thanh tìm kiếm & lọc */}
      <form
        onSubmit={handleSearch}
        className="card"
        style={{ display: "flex", flexWrap: "wrap", gap: 12, alignItems: "center" }}
      >
        <input
          type="text"
          className="input"
          style={{ flex: "1 1 240px" }}
          placeholder="Tìm theo họ tên hoặc mã (ví dụ: CE100001)..."
          value={keyword}
          onChange={(e) => setKeyword(e.target.value)}
        />
        <select
          className="select"
          value={hasFace}
          onChange={(e) => setHasFace(e.target.value)}
        >
          <option value="">Tất cả trạng thái mặt</option>
          <option value="true">Đã đăng ký khuôn mặt</option>
          <option value="false">Chưa có khuôn mặt</option>
        </select>
        <button type="submit" className="btn btn-primary">
          <Search size={15} /> Tìm kiếm
        </button>
        <button type="button" className="btn btn-outline" onClick={handleReset} title="Đặt lại">
          <RotateCcw size={15} />
        </button>
      </form>

      {banner && <div className={`alert alert-${banner.type}`}>{banner.text}</div>}

      {/* Bảng người dùng */}
      <div className="card">
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Mã người dùng</th>
                <th>Họ tên</th>
                <th>Ngày tạo</th>
                <th>Khuôn mặt</th>
                <th>Hôm nay</th>
                <th>Hành động</th>
              </tr>
            </thead>
            <tbody>
              {loading ? (
                <tr>
                  <td colSpan={6} style={{ textAlign: "center", padding: 24, color: "var(--muted)" }}>
                    Đang tải danh sách...
                  </td>
                </tr>
              ) : items.length === 0 ? (
                <tr>
                  <td colSpan={6} style={{ textAlign: "center", padding: 24, color: "var(--muted)" }}>
                    Chưa có người dùng nào phù hợp.
                  </td>
                </tr>
              ) : (
                items.map((user) => {
                  const statusMeta = TODAY_STATUS_BADGE[user.todayStatus] || TODAY_STATUS_BADGE.NOT_CHECKED_IN;
                  const isBusy = busyId === user.id;
                  return (
                    <tr key={user.id}>
                      <td style={{ fontWeight: 600 }}>{user.userCode}</td>
                      <td>{user.fullName}</td>
                      <td>{formatDate(user.createdAt)}</td>
                      <td>
                        <span className={`badge ${user.hasFace ? "badge-success" : "badge-neutral"}`}>
                          {user.hasFace ? "Đã đăng ký" : "Chưa có mặt"}
                        </span>
                      </td>
                      <td>
                        <span className={`badge ${statusMeta.cls}`}>{statusMeta.label}</span>
                      </td>
                      <td>
                        <div style={{ display: "flex", flexWrap: "wrap", gap: 8 }}>
                          {user.hasFace ? (
                            <button
                              type="button"
                              className="btn btn-outline"
                              style={{ padding: "5px 10px", fontSize: "0.82rem" }}
                              onClick={() => handleDeleteFace(user)}
                              disabled={isBusy}
                            >
                              <UserX size={14} /> Xóa mặt
                            </button>
                          ) : (
                            <button
                              type="button"
                              className="btn btn-primary"
                              style={{ padding: "5px 10px", fontSize: "0.82rem" }}
                              onClick={() => navigate(`/enroll?userId=${user.id}`)}
                              disabled={isBusy}
                            >
                              <ScanFace size={14} /> Đăng ký mặt
                            </button>
                          )}

                          <button
                            type="button"
                            className="btn btn-danger"
                            style={{ padding: "5px 10px", fontSize: "0.82rem" }}
                            onClick={() => handleDeleteUser(user)}
                            disabled={isBusy}
                          >
                            <Trash2 size={14} /> Xóa user
                          </button>
                        </div>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>

        {/* Phân trang */}
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginTop: 16 }}>
          <span style={{ fontSize: "0.88rem", color: "var(--muted)" }}>
            Tổng cộng: <strong>{pageData.totalElements}</strong> người dùng
          </span>
          <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
            <button
              type="button"
              className="btn btn-outline"
              disabled={page <= 0 || loading}
              onClick={() => setPage((p) => Math.max(0, p - 1))}
            >
              <ChevronLeft size={16} /> Trước
            </button>
            <span style={{ fontSize: "0.9rem", fontWeight: 600 }}>
              Trang {pageData.totalPages === 0 ? 0 : page + 1} / {pageData.totalPages}
            </span>
            <button
              type="button"
              className="btn btn-outline"
              disabled={page + 1 >= pageData.totalPages || loading}
              onClick={() => setPage((p) => p + 1)}
            >
              Sau <ChevronRight size={16} />
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}