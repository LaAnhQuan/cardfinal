import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AppComponent } from './app.component';

describe('AppComponent', () => {
  it('hien tieu de he thong', async () => {
    await TestBed.configureTestingModule({
      imports: [AppComponent],
      providers: [provideRouter([])],
    }).compileComponents();
    const f = TestBed.createComponent(AppComponent);
    f.detectChanges();
    expect((f.nativeElement as HTMLElement).textContent).toContain('Thẻ sạc xe điện');
  });
});
