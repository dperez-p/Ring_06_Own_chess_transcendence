import { Component, OnInit, inject } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';

import { AuthService } from './core/auth.service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink],
  templateUrl: './app.component.html',
})
export class AppComponent implements OnInit {
  auth = inject(AuthService);

  ngOnInit(): void {
    // Restore the user after a page reload (the token survives in localStorage).
    this.auth.loadUser();
  }
}
