import axiosClient from "./axiosClient";

const faceApi = {
  enrollNewUser(fullName, imageBlobs) {
    const formData = new FormData();
    formData.append("fullName", fullName);
    imageBlobs.forEach((blob, index) => {
      formData.append("files", blob, `shot_${index + 1}.jpg`);
    });
    return axiosClient.post("/api/faces/enroll", formData);
  },

  reEnrollUser(userId, imageBlobs) {
    const formData = new FormData();
    imageBlobs.forEach((blob, index) => {
      formData.append("files", blob, `shot_${index + 1}.jpg`);
    });
    return axiosClient.post(`/api/faces/users/${userId}/enroll`, formData);
  },
};

export default faceApi;