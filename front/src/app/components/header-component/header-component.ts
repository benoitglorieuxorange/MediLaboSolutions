import { Component, inject } from '@angular/core';
import { AuthService } from '../../services/auth-service';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';

@Component({
    imports: [RouterLink, RouterLinkActive],
    selector: 'app-header-component',
    styleUrls: ['./header-component.css'],
    templateUrl: './header-component.html',
})
export class HeaderComponent {
    private readonly authService = inject(AuthService);
    private readonly router = inject(Router);

    userRole = this.authService.getRoles()[0] ?? '';

    logout(): void {
        this.authService.logout();
        this.router.navigate(['/login']);
    }
}
