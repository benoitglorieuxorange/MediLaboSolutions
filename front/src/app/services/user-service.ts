import { Injectable, signal, inject } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { CreateUserRequest, UpdateUserRequest, User } from '../models/user-model';
import { HttpClient } from '@angular/common/http';

@Injectable({
  providedIn: 'root',
})
export class UserService {
  private http = inject(HttpClient);
  private apiUrl = 'http://localhost:8080/api/users';

  private usersSignal = signal<User[]>([]);

  users = this.usersSignal.asReadonly();

  // GetAllUsers : retrieve all users
  loadUsers(): Observable<User[]> {
    return this.http.get<User[]>(this.apiUrl).pipe(tap((users) => this.usersSignal.set(users)));
  }

  // CreateUser : create a new user
  createUser(userRequest: CreateUserRequest): Observable<User> {
    return this.http.post<User>(this.apiUrl, userRequest).pipe(
      tap((newUser) => {
        this.usersSignal.update((users) => [...users, newUser]);
      }),
    );
  }

  //UpdateUser : update an existing user
  updateUser(userId: number, userRequest: UpdateUserRequest): Observable<User> {
    const url = `${this.apiUrl}/${userId}`;
    return this.http.put<User>(url, userRequest).pipe(
      tap((updatedUser) => {
        this.usersSignal.update((users) =>
          users.map((user) => (user.id === updatedUser.id ? updatedUser : user)),
        );
      }),
    );
  }

  //DeleteUser : supprimer un utilisateur existant
  deleteUser(userId: number): Observable<void> {
    const url = `${this.apiUrl}/${userId}`;
    return this.http.delete<void>(url).pipe(
      tap(() => {
        this.usersSignal.update((users) => users.filter((user) => user.id !== userId));
      }),
    );
  }
}



