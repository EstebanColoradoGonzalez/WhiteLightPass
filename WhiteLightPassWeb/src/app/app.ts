import { Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';

import { ScreenNavigator } from './core/navigation/screen-navigator';
import { Startup } from './core/startup';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet],
  templateUrl: './app.html',
})
export class App {
  protected readonly isOnlyTab = inject(Startup).isOnlyTab;

  constructor() {
    if (this.isOnlyTab) inject(ScreenNavigator).start();
  }
}
