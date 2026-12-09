import { Routes } from '@angular/router';
import { LoginComponent } from './components/login-component/login-component';
import { authGuard } from './guards/auth-guard';
import { CaseComponent } from './components/case-component/case-component';
import { NoteComponent } from './components/note-component/note-component';
import { NotePatientComponent } from './components/notePatient-component/notePatient-component';
import { UserComponent } from './components/user-component/user-component';

export const routes: Routes = [
    { path: 'login', component: LoginComponent },
    { path: 'cases', component: CaseComponent, canActivate: [authGuard] },
    { path: 'cases/:patientId/notes', component: NotePatientComponent, canActivate: [authGuard] },
    { path: 'notes', component: NoteComponent, canActivate: [authGuard] },
    { path: 'users', component: UserComponent, canActivate: [authGuard] },
    { path: '', redirectTo: 'login', pathMatch: 'full' }
];
