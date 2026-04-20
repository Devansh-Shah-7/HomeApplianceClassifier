import { Component, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ClassifierService, PredictionResponse } from '../../services/classifier';

@Component({
  selector: 'app-classifier',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './classifier.html',
  styleUrl: './classifier.css'
})
export class ClassifierComponent {

  selectedFile: File | null = null;
  previewUrl: string | null = null;
  result: PredictionResponse | null = null;
  loading = false;
  error: string | null = null;
  isDragging = false;

  applianceClasses = [
    'Air Conditioner', 'Ceiling Fan', 'Microwave',
    'Refrigerator', 'Television', 'Washing Machine', 'Other'
  ];

  constructor(
    private classifierService: ClassifierService,
    private cdr: ChangeDetectorRef
  ) {}

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    if (input.files && input.files[0]) {
      this.loadFile(input.files[0]);
    }
  }

  onDragOver(event: DragEvent): void {
    event.preventDefault();
    this.isDragging = true;
  }

  onDragLeave(event: DragEvent): void {
    this.isDragging = false;
  }

  onDrop(event: DragEvent): void {
    event.preventDefault();
    this.isDragging = false;
    const file = event.dataTransfer?.files[0];
    if (file && file.type.startsWith('image/')) {
      this.loadFile(file);
    }
  }

  loadFile(file: File): void {
    this.selectedFile = file;
    this.result = null;
    this.error = null;
    const reader = new FileReader();
    reader.onload = () => {
      this.previewUrl = reader.result as string;
      this.cdr.detectChanges();
    };
    reader.readAsDataURL(file);
  }

  classify(): void {
    if (!this.selectedFile) return;
    this.loading = true;
    this.result = null;
    this.error = null;
    this.cdr.detectChanges();

    this.classifierService.classify(this.selectedFile).subscribe({
      next: (res) => {
        this.result = res;
        this.loading = false;
        this.cdr.detectChanges();
      },
      error: (err) => {
        this.error = 'Something went wrong. Please try again.';
        this.loading = false;
        this.cdr.detectChanges();
        console.error(err);
      }
    });
  }

  isSuccess(): boolean {
    return !!this.result?.statusMessage?.startsWith('Detected');
  }

  isWarning(): boolean {
    return !!this.result?.statusMessage?.includes('WARNING');
  }

  isRejected(): boolean {
    return !!this.result?.statusMessage?.includes('REJECTED');
  }

  getConfidencePercent(confidence: number): string {
    return (confidence * 100).toFixed(1) + '%';
  }

  getFileSize(): string {
    if (!this.selectedFile) return '';
    const kb = this.selectedFile.size / 1024;
    return kb > 1024 ? (kb / 1024).toFixed(1) + ' MB' : kb.toFixed(0) + ' KB';
  }
}