import { Routes } from '@angular/router';

import { authGuard } from './core/auth.guard';
import { GameComponent } from './pages/game/game.component';
import { LobbyComponent } from './pages/lobby/lobby.component';
import { LoginComponent } from './pages/login/login.component';
import { RegisterComponent } from './pages/register/register.component';
import { PrivacyComponent } from './pages/legal/privacy.component';
import { TermsComponent } from './pages/legal/terms.component';
import { StatsComponent } from './pages/stats/stats.component';
import { OAuthCallbackComponent } from './pages/oauth-callback/oauth-callback.component';
import { SecurityComponent } from './pages/security/security.component';

export const routes: Routes = [
  { path: '', component: LobbyComponent, canActivate: [authGuard] },
  { path: 'games/:id', component: GameComponent, canActivate: [authGuard] },
  { path: 'login', component: LoginComponent },
  { path: 'oauth/callback', component: OAuthCallbackComponent },
  { path: 'register', component: RegisterComponent },
  { path: 'privacy', component: PrivacyComponent },
  { path: 'terms', component: TermsComponent },
  { path: 'stats', component: StatsComponent, canActivate: [authGuard] },
  { path: 'security', component: SecurityComponent, canActivate: [authGuard] },
  { path: '**', redirectTo: '' },
];
