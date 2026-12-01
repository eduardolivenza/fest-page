-- The order feature was never used (the public site has no checkout): remove its tables.
-- Products are no longer protected by "OrderItem_productId_fkey" (ON DELETE RESTRICT) once this runs.
DROP TABLE "OrderItem";
DROP TABLE "Order";
DROP TABLE "Customer";
DROP TYPE "OrderStatus";
