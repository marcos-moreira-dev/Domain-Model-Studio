export interface CatalogPort { find(id: string): Product | undefined; }
export class Product { constructor(public id: string) {} }
export class CatalogService implements CatalogPort { find(id: string): Product | undefined { return new Product(id); } }
