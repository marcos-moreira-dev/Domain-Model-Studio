export interface Repository<T> {
  find(id: string): Promise<T>;
}

export class Product {
  constructor(public readonly id: string) {}
}

export type ProductView = {
  product: Product;
  tags: string[];
};

export class ProductService implements Repository<Product> {
  constructor(private readonly cache: Map<string, Product>) {}

  async find(id: string): Promise<Product> {
    return this.cache.get(id)!;
  }
}
