-- 扩展人脸图片字段以支持 base64 存储
ALTER TABLE attendance_record MODIFY COLUMN face_image_url MEDIUMTEXT COMMENT '人脸图片(base64或URL)';
