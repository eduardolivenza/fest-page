export type ProductCategory = 'BED' | 'MATTRESS' | 'PILLOW' | 'ACCESSORY';

export interface ProductImage {
  id: string;
  url: string;
  alt: string | null;
  /** Order on the product page: the lowest is the main picture. */
  position: number;
  productId: string;
}

export interface ProductSize {
  id: string;
  width: number;
  length: number;
  price: number;
  productId: string;
}

/** A product's text in another language; null fields fall back to the Spanish base text. */
export interface ProductTranslation {
  name: string | null;
  description: string | null;
}

export interface Product {
  id: string;
  /** Base text, in Spanish. */
  name: string;
  slug: string;
  /** Base text, in Spanish. */
  description: string | null;
  price: number;
  category: ProductCategory;
  images: ProductImage[];
  sizes: ProductSize[];
  featured: boolean;
  createdAt: Date;
  updatedAt: Date;
  /** Other languages by locale (Catalan for now). Optional: an older API may not send it. */
  translations?: Partial<Record<'ca', ProductTranslation>>;
}

export interface ContactRequest {
  id: string;
  name: string;
  email: string;
  phone: string | null;
  message: string;
  read: boolean;
  createdAt: Date;
}

/** A question and its answer in one language. */
export interface FaqText {
  question: string;
  answer: string;
}

/** A question of the public site's FAQ (home page), in Catalan and Spanish; `position` orders them from 0. */
export interface Faq {
  id: string;
  position: number;
  ca: FaqText;
  es: FaqText;
  createdAt: Date;
  updatedAt: Date;
}

/** Back office: an email address that receives every contact form message. */
export interface NotificationRecipient {
  id: string;
  email: string;
  createdAt: Date;
}

/** ADMIN manages back-office users; USER uses the rest of the back office and only their own account. */
export type AdminRole = 'ADMIN' | 'USER';

export interface AdminUser {
  id: string;
  email: string;
  name: string;
  role: AdminRole;
  createdAt: Date;
}

// API request/response shapes
export interface PaginatedResponse<T> {
  data: T[];
  total: number;
  page: number;
  pageSize: number;
  totalPages: number;
}

export interface ApiError {
  message: string;
  code?: string;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface LoginResponse {
  token: string;
  user: AdminUser;
}

export interface CreateProductRequest {
  name: string;
  slug: string;
  description?: string;
  price: number;
  category: ProductCategory;
  featured?: boolean;
}

export interface CreateContactRequest {
  name: string;
  email: string;
  phone?: string;
  message: string;
}
