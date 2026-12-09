import { Component, inject, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { HeaderComponent } from './components/header-component/header-component';
import { AuthService } from './services/auth-service';
@Component({
    imports: [RouterOutlet, HeaderComponent],
    selector: 'app-root',
    styleUrls: ['./app.css'],
    templateUrl: './app.html',
})
export class App {
    protected readonly title = signal('medilabo-front');
    protected readonly authService = inject(AuthService);
}
