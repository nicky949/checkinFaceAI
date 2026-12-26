import axios from "axios";

const axiosClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || "http://localhost:8080",
  timeout: 20000,
});

// Interceptor xử lý phản hồi tập trung từ Spring Boot (ApiResponse)
axiosClient.interceptors.response.use(
  (response) => {
    // Trả thẳng object ApiResponse: { success, message, data, timestamp }
    return response.data;
  },
  (error) => {
    // Trường hợp Spring Boot trả về JSON lỗi chuẩn ApiResponse (4xx / 5xx)
    if (error.response && error.response.data) {
      const { errorCode, message } = error.response.data;
      return Promise.reject({
        status: error.response.status,
        errorCode: errorCode || "API_ERROR",
        message: message || "Yêu cầu thất bại. Vui lòng thử lại.",
      });
    }

    // Trường hợp mất mạng, tắt Spring Boot hoặc quá thời gian timeout
    if (error.code === "ECONNABORTED") {
      return Promise.reject({
        status: 0,
        errorCode: "TIMEOUT",
        message: "Hệ thống phản hồi quá chậm. Vui lòng thử lại.",
      });
    }

    return Promise.reject({
      status: 0,
      errorCode: "NETWORK_ERROR",
      message: "Không thể kết nối tới máy chủ Backend (http://localhost:8080).",
    });
  }
);

export default axiosClient;