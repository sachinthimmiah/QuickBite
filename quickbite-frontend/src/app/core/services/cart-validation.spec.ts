import { TestBed } from '@angular/core/testing';

import { CartValidation } from './cart-validation';

describe('CartValidation', () => {
  let service: CartValidation;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(CartValidation);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
