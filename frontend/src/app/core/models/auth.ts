import { User } from './user';

export interface LoginRequest {
  email: string;
  password: string;
}

export interface AuthResponse {
  accessToken: string;
  tokenType?: string;
  expiresIn?: number;
  user?: User;
}

export interface ApiResponse<T> {
  success?: boolean;
  message?: string;
  data: T;
}
