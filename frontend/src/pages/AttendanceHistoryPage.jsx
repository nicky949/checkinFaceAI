import { useEffect, useState } from "react";
import { Eye, Filter, RotateCcw, ChevronLeft, ChevronRight } from "lucide-react";
import attendanceApi from "../api/attendanceApi";
import userApi from "../api/userApi";
import AttendanceDetailModal from "../components/AttendanceDetailModal";

const INITIAL_FILTERS = {
  userId: "",
  fromDate: "",
  toDate: "",
  action: "",
};

function formatDateTime(isoString) {
  if (!isoString) return "-";
  return new Date(isoString).toLocaleString("vi-VN");
}

export default function AttendanceHistoryPage() {
  const [users, setUsers] = useState([]);
  const [filters, setFilters] = useState(INITIAL_FILTERS);
  const [appliedFilters, setAppliedFilters] = useState(INITIAL_FILTERS);
  const [page, setPage] = useState(0);
  const pageSize = 10;

  const [pageData, setPageData] = useState({
    items: [],
    page: 0,
    size: pageSize,
    totalElements: 0,
    totalPages: 0,
  });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [selectedLogId, setSelectedLogId] = useState(null);

  // Tải danh sách người dùng cho dropdown lọc
  useEffect(() => {
    userApi
      .getUsers({ page: 0, size: 100 })
      .then((res) => setUsers(res.data?.items || []))
      .catch(() => setUsers([]));
  }, []);

  // Tải lịch sử điểm danh khi bộ lọc hoặc số trang thay đổi
  useEffect(() => {
    let cancelled = false;

    async function fetchHistory() {
      setLoading(true);
      setError(null);
      try {
        const res = await attendanceApi.getHistory({
          ...appliedFilters,
          page,
          size: pageSize,
        });
        if (!cancelled && res.data) {
          setPageData(res.data);
        }
      } catch (err) {
        if (!cancelled) setError(err.message || "Không thể tải lịch sử điểm danh.");
      } finally {
        if (!cancelled) setLoading(false);
      }
    }

    fetchHistory();
    return () => {
      cancelled = true;
    };
  }, [appliedFilters, page]);

  const handleApplyFilter = (e) => {
    e.preventDefault();
    setPage(0);
    setAppliedFilters({ ...filters });
  };

  const handleReset = () => {
    setFilters(INITIAL_FILTERS);
    setAppliedFilters(INITIAL_FILTERS);
    setPage(0);
  };

  const items = pageData.items || [];

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 20 }}>
      <div className="card">
        <h2 style={{ marginBottom: 6 }}>Lịch sử Điểm danh</h2>
        <p style={{ color: "var(--muted)", fontSize: "0.92rem" }}>
          Tra cứu toàn bộ lượt Check-in / Check-out theo người dùng, khoảng ngày và xem chi tiết bản ghi.
        </p>
      </div>

      {/* Thanh bộ lọc */}
      <form
        onSubmit={handleApplyFilter}
        className="card"
        style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(170px, 1fr))", gap: 12, alignItems: "end" }}
      >
        <div style={{ display: "flex", flexDirection: "column", gap: 4 }}>
          <label style={{ fontSize: "0.84rem", fontWeight: 600 }}>Người dùng</label>
          <select
            className="select"
            value={filters.userId}
            onChange={(e) => setFilters((f) => ({ ...f, userId: e.target.value }))}
          >
            <option value="">Tất cả người dùng</option>
            {users.map((u) => (
              <option key={u.id} value={u.id}>
                {u.userCode} - {u.fullName}
              </option>
            ))}
          </select>
        </div>

        <div style={{ display: "flex", flexDirection: "column", gap: 4 }}>
          <label style={{ fontSize: "0.84rem", fontWeight: 600 }}>Từ ngày</label>
          <input
            type="date"
            className="input"
            value={filters.fromDate}
            onChange={(e) => setFilters((f) => ({ ...f, fromDate: e.target.value }))}
          />
        </div>

        <div style={{ display: "flex", flexDirection: "column", gap: 4 }}>
          <label style={{ fontSize: "0.84rem", fontWeight: 600 }}>Đến ngày</label>
          <input
            type="date"
            className="input"
            value={filters.toDate}
            onChange={(e) => setFilters((f) => ({ ...f, toDate: e.target.value }))}
          />
        </div>

        <div style={{ display: "flex", flexDirection: "column", gap: 4 }}>
          <label style={{ fontSize: "0.84rem", fontWeight: 600 }}>Hành động</label>
          <select
            className="select"
            value={filters.action}
            onChange={(e) => setFilters((f) => ({ ...f, action: e.target.value }))}
          >
            <option value="">Tất cả</option>
            <option value="CHECK_IN">CHECK_IN</option>
            <option value="CHECK_OUT">CHECK_OUT</option>
          </select>
        </div>

        <div style={{ display: "flex", gap: 8 }}>
          <button type="submit" className="btn btn-primary" style={{ flex: 1 }}>
            <Filter size={15} /> Lọc
          </button>
          <button type="button" className="btn btn-outline" onClick={handleReset} title="Đặt lại bộ lọc">
            <RotateCcw size={15} />
          </button>
        </div>
      </form>

      {error && <div className="alert alert-danger">{error}</div>}

      {/* Bảng dữ liệu */}
      <div className="card">
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>STT</th>
                <th>Mã người dùng</th>
                <th>Họ tên</th>
                <th>Hành động</th>
                <th>Điểm khớp</th>
                <th>Thời gian</th>
                <th>Thao tác</th>
              </tr>
            </thead>
            <tbody>
              {loading ? (
                <tr>
                  <td colSpan={7} style={{ textAlign: "center", padding: 24, color: "var(--muted)" }}>
                    Đang tải dữ liệu...
                  </td>
                </tr>
              ) : items.length === 0 ? (
                <tr>
                  <td colSpan={7} style={{ textAlign: "center", padding: 24, color: "var(--muted)" }}>
                    Không có dữ liệu phù hợp với bộ lọc.
                  </td>
                </tr>
              ) : (
                items.map((item, idx) => (
                  <tr key={item.id}>
                    <td>{page * pageSize + idx + 1}</td>
                    <td>{item.userCode}</td>
                    <td style={{ fontWeight: 600 }}>{item.fullName}</td>
                    <td>
                      <span className={`badge ${item.action === "CHECK_IN" ? "badge-success" : "badge-info"}`}>
                        {item.action}
                      </span>
                    </td>
                    <td>{(Number(item.simScore) * 100).toFixed(2)}%</td>
                    <td>{formatDateTime(item.loggedAt)}</td>
                    <td>
                      <button
                        type="button"
                        className="btn btn-outline"
                        style={{ padding: "5px 10px", fontSize: "0.82rem" }}
                        onClick={() => setSelectedLogId(item.id)}
                      >
                        <Eye size={14} /> Xem chi tiết
                      </button>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>

        {/* Thanh phân trang */}
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginTop: 16 }}>
          <span style={{ fontSize: "0.88rem", color: "var(--muted)" }}>
            Tổng cộng: <strong>{pageData.totalElements}</strong> bản ghi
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

      {/* Modal chi tiết */}
      <AttendanceDetailModal logId={selectedLogId} onClose={() => setSelectedLogId(null)} />
    </div>
  );
}