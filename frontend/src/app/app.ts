import { Component } from '@angular/core';
import { ClassifierComponent } from './components/classifier/classifier';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [ClassifierComponent],
  templateUrl: './app.html'
})
export class AppComponent {}