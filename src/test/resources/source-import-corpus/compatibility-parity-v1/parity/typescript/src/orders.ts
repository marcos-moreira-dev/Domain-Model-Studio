export class Order { constructor(public readonly id: string) {} }
export interface OrderRepository { save(order: Order): void; }
export class OrderService { constructor(private readonly repository: OrderRepository) {} save(order: Order): void { this.repository.save(order); } }
