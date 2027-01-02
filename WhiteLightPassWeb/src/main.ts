import { bootstrapApplication } from '@angular/platform-browser';

import { App } from './app/app';
import { appConfig } from './app/app.config';

// An error here is a defect, not something that the user can solve. Nothing is written in the console (EST-30).
void bootstrapApplication(App, appConfig);
