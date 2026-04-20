import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface LabelScore {
  label: string;
  confidence: number;
}

export interface PredictionResponse {
  topLabel: string;
  topConfidence: number;
  allPredictions: LabelScore[];
  statusMessage: string;
}

@Injectable({
  providedIn: 'root'
})
export class ClassifierService {

  private apiUrl = 'http://localhost:8080/api/predict';

  constructor(private http: HttpClient) {}

  classify(imageFile: File): Observable<PredictionResponse> {
    const formData = new FormData();
    formData.append('image', imageFile);
    return this.http.post<PredictionResponse>(this.apiUrl, formData);
  }
}