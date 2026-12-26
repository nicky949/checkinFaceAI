import axiosClient from "./axiosClient";

const statsApi = {
  getDashboardStats() {
    return axiosClient.get("/api/stats/dashboard");
  },

  getSystemHealth() {
    return axiosClient.get("/api/system/health");
  },
};

export default statsApi;