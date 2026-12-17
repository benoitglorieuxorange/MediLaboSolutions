import { Injectable, signal, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { LoginResponse } from '../models/auth-models';


@Injectable({
    providedIn: 'root',
})
export class AuthService {
    private apiUrl = 'http://localhost:8080/auth/login';
    private http = inject(HttpClient);

    isLoggedIn = signal<boolean>(!!localStorage.getItem('token'));

    login(email: string, password: string): Observable<LoginResponse> {
        return this.http.post<LoginResponse>(this.apiUrl, { email, password });
    }

    saveTokens(token: string, refreshToken: string): void {
        localStorage.setItem('token', token);
        localStorage.setItem('refreshToken', refreshToken);
        this.isLoggedIn.set(true);
    }

    getRefreshToken() { return localStorage.getItem('refreshToken'); }

    refresh(): Observable<{ token: string }> {
      return this.http.post<{ token: string }>('http://localhost:8080/auth/refresh',
        { refreshToken: this.getRefreshToken() });
    }


    getToken(): string | null {
        return localStorage.getItem('token');
    }


    private decodePayload(token: string): { exp: number; roles?: string[] } {
        const base64 = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
        return JSON.parse(atob(base64));
    }

    getRoles(): string[] {
        const token = this.getToken();
        return token ? this.decodePayload(token).roles ?? [] : [];
    }

    logout(): void {
        localStorage.removeItem('token');
        localStorage.removeItem('refreshToken');
        this.isLoggedIn.set(false);
    }

    isTokenExpired(token: string): boolean {
        const payload = JSON.parse(atob(token.split('.')[1]));
        return payload.exp * 1000 < Date.now();
    }


}
