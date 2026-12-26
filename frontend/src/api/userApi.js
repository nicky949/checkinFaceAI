import axiosClient from "./axiosClient";

const userApi = {
  getUsers(params = {}) {
    const cleanParams = Object.fromEntries(
      Object.entries(params).filter(([, value]) => value !== "" && value !== null && value !== undefined)
    );
    return axiosClient.get("/api/users", { params: cleanParams });
  },

  getUserById(id) {
    return axiosClient.get(`/api/users/${id}`);
  },

  deleteUserFace(id) {
    return axiosClient.delete(`/api/users/${id}/face`);
  },

  deleteUser(id) {
    return axiosClient.delete(`/api/users/${id}`);
  },
};

export default userApi;