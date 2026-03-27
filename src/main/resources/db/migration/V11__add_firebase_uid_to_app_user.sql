ALTER TABLE app_user ADD COLUMN firebase_uid VARCHAR(128);
CREATE UNIQUE INDEX idx_app_user_firebase_uid ON app_user(firebase_uid);
