export interface OrderPort<T> { save(value: T): void; }
export class Order { constructor(public readonly id: string) {} }
export class OrderService { constructor(private readonly port: OrderPort<Order>) {} }
