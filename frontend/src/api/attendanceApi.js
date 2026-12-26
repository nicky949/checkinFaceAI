import axiosClient from "./axiosClient";

const attendanceApi = {
  checkIn(imageBlob) {
    const formData = new FormData();
    formData.append("file", imageBlob, "checkin.jpg");
    return axiosClient.post("/api/attendance/check-in", formData);
  },

  checkOut(imageBlob) {
    const formData = new FormData();
    formData.append("file", imageBlob, "checkout.jpg");
    return axiosClient.post("/api/attendance/check-out", formData);
  },

  getHistory(params = {}) {
    const cleanParams = Object.fromEntries(
      Object.entries(params).filter(([, value]) => value !== "" && value !== null && value !== undefined)
    );
    return axiosClient.get("/api/attendance", { params: cleanParams });
  },

  getDetail(id) {
    return axiosClient.get(`/api/attendance/${id}`);
  },
};

export default attendanceApi;