import { bootstrapApplication } from '@angular/platform-browser';
import { appConfig } from './app/app.config';
import { AppComponent } from './app/app.component';
import { docThamSoMay } from './app/may';

docThamSoMay(); // ?bridge=8091&tram=2: tab nay la may nao

bootstrapApplication(AppComponent, appConfig)
  .catch((err) => console.error(err));
