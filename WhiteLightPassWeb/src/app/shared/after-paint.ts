/** Waits until the browser drew the last changes. What follows may leave the page still for a while. */
export function afterPaint(): Promise<void> {
  return new Promise((resolve) => requestAnimationFrame(() => setTimeout(resolve)));
}
