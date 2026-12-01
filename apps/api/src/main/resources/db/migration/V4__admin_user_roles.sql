-- Back-office roles: ADMIN manages users, USER manages only their own account. Existing users become ADMIN.
-- "passwordChangedAt": login tokens issued before it are rejected (password reset or change ends old sessions).
-- New columns with a default / nullable: backwards compatible with the previous api version.
ALTER TABLE "AdminUser" ADD COLUMN "role" TEXT NOT NULL DEFAULT 'ADMIN';
ALTER TABLE "AdminUser" ADD CONSTRAINT "AdminUser_role_check" CHECK ("role" IN ('ADMIN', 'USER'));
ALTER TABLE "AdminUser" ADD COLUMN "passwordChangedAt" TIMESTAMP(3);
