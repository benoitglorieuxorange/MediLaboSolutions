import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { UserService } from '../../services/user-service';
import { CreateUserRequest, Role, UpdateUserRequest, User } from '../../models/user-model';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';

@Component({
  imports: [ReactiveFormsModule],
  standalone: true,
  selector: 'app-user-component',
  styleUrl: './user-component.css',
  templateUrl: './user-component.html',
})
export class UserComponent implements OnInit {
  private userService = inject(UserService);

  //signals for error and success messages, and user list
  errorMessage = signal<string | null>(null);
  successMessage = signal<string | null>(null);
  userList = this.userService.users;

  editingId = signal<number | null>(null);
  isEditing = computed(() => this.editingId() !== null);

  //enum for user roles
  readonly roles: Role[] = ['ADMIN', 'USER', 'MEDIC'];

  // Form controls for user creation and editing
  userForm = new FormGroup({
    firstName: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    lastName: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    email: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.email],
    }),
    role: new FormControl<Role>('USER', { nonNullable: true, validators: [Validators.required] }),
    password: new FormControl('', {
      nonNullable: true,
      validators: [Validators.minLength(8), Validators.maxLength(100)],
    }),
  });

  ngOnInit(): void {
    this.userService.loadUsers().subscribe({
      error: () => this.errorMessage.set('Impossible de charger les utilisateurs.'),
    });
  }

  editUser(user: User): void {
    this.editingId.set(user.id);
    this.userForm.reset({ ...user, password: '' });
    this.successMessage.set(null);
    this.errorMessage.set(null);
  }

  submitForm(): void {
    if (this.userForm.invalid) {
      this.userForm.markAllAsTouched();
      this.successMessage.set(null);
      this.errorMessage.set('Veuillez remplir correctement tous les champs obligatoires.');
      return;
    }

    const id = this.editingId();
    const userData = this.userForm.getRawValue();

    const { password, ...rest } = this.userForm.value;
    const payload = password ? { ...rest, password } : rest;

    const request$ = id
      ? this.userService.updateUser(id, userData satisfies UpdateUserRequest)
      : this.userService.createUser(userData satisfies CreateUserRequest);

    request$.subscribe({
      next: () => {
        this.resetForm();
        this.successMessage.set(
          id ? 'Utilisateur mis à jour avec succès.' : 'Utilisateur créé avec succès.',
        );
        this.errorMessage.set(null);
      },
      error: () => {
        this.successMessage.set(null);
        this.errorMessage.set('Une erreur est survenue lors de la soumission du formulaire.');
      },
    });
  }

  deleteUser(user: User): void {
    this.userService.deleteUser(user.id).subscribe({
      next: () => {
        this.successMessage.set('Utilisateur supprimé avec succès.');
        this.errorMessage.set(null);
      },
      error: () => {
        this.successMessage.set(null);
        this.errorMessage.set("Une erreur est survenue lors de la suppression de l'utilisateur.");
      },
    });
  }

  resetForm(): void {
    this.editingId.set(null);
    this.userForm.reset();
    this.successMessage.set(null);
    this.errorMessage.set(null);
  }
}
