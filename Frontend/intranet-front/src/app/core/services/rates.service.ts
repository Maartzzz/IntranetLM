import { Injectable, inject } from '@angular/core'; import { HttpClient } from '@angular/common/http'; import { Observable } from 'rxjs';
import { AdditionalService,AdditionalServiceRequest,ServiceRateRule,ServiceRateRuleRequest,RateQuoteRequest,RateQuoteResponse,RateRange,RateRangeRequest } from '../models/rates.models';
@Injectable({providedIn:'root'}) export class RatesService { private http=inject(HttpClient); private base='/api/rates';
 listServices():Observable<AdditionalService[]>{return this.http.get<AdditionalService[]>(`${this.base}/additional-services/admin`)}
 saveService(r:AdditionalServiceRequest,id?:number):Observable<AdditionalService>{return id?this.http.put<AdditionalService>(`${this.base}/additional-services/${id}`,r):this.http.post<AdditionalService>(`${this.base}/additional-services`,r)}
 setServiceStatus(id:number,active:boolean):Observable<AdditionalService>{return this.http.patch<AdditionalService>(`${this.base}/additional-services/${id}/status`,{active})}
 listRules():Observable<ServiceRateRule[]>{return this.http.get<ServiceRateRule[]>(`${this.base}/rules`)}
 saveRule(r:ServiceRateRuleRequest,id?:number):Observable<ServiceRateRule>{return id?this.http.put<ServiceRateRule>(`${this.base}/rules/${id}`,r):this.http.post<ServiceRateRule>(`${this.base}/rules`,r)}
 setRuleStatus(id:number,active:boolean):Observable<ServiceRateRule>{return this.http.patch<ServiceRateRule>(`${this.base}/rules/${id}/status`,{active})}
 listWeightRanges():Observable<RateRange[]>{return this.http.get<RateRange[]>(`${this.base}/ranges/weight`)}
 saveWeightRange(r:RateRangeRequest,id?:number):Observable<RateRange>{return id?this.http.put<RateRange>(`${this.base}/ranges/weight/${id}`,r):this.http.post<RateRange>(`${this.base}/ranges/weight`,r)}
 setWeightRangeStatus(id:number,active:boolean):Observable<RateRange>{return this.http.patch<RateRange>(`${this.base}/ranges/weight/${id}/status`,{active})}
 listVolumeRanges():Observable<RateRange[]>{return this.http.get<RateRange[]>(`${this.base}/ranges/volume`)}
 saveVolumeRange(r:RateRangeRequest,id?:number):Observable<RateRange>{return id?this.http.put<RateRange>(`${this.base}/ranges/volume/${id}`,r):this.http.post<RateRange>(`${this.base}/ranges/volume`,r)}
 setVolumeRangeStatus(id:number,active:boolean):Observable<RateRange>{return this.http.patch<RateRange>(`${this.base}/ranges/volume/${id}/status`,{active})}
 quote(r:RateQuoteRequest):Observable<RateQuoteResponse>{return this.http.post<RateQuoteResponse>(`${this.base}/quote`,r)}
}
