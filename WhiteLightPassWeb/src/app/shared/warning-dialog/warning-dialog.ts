import { Component, ElementRef, afterNextRender, input, output, viewChild } from '@angular/core';

/** Shows the warnings, each one in its paragraph, until the user accepts or cancels. */
@Component({
  selector: 'app-warning-dialog',
  templateUrl: './warning-dialog.html',
  styleUrl: './warning-dialog.css',
})
export class WarningDialog {
  readonly heading = input.required<string>();
  readonly warnings = input.required<readonly string[]>();
  readonly accepted = output<void>();
  readonly cancelled = output<void>();

  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

  constructor() {
    afterNextRender(() => this.dialog().nativeElement.showModal());
  }
}
