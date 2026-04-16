-- 楼栋名称唯一性改为按校区：同一校区内不可重复，不同校区可同名
-- 执行方式: mysql -u root -p dormitory_db < migration_building_name.sql
-- 或通过 Docker: docker exec -i dormitory-mysql mysql -uroot -proot123456 dormitory_db < backend/src/main/resources/db/migration_building_name.sql

ALTER TABLE building DROP INDEX building_name;
ALTER TABLE building ADD UNIQUE KEY uk_campus_building_name (campus_id, building_name);
