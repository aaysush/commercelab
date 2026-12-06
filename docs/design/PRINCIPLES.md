# CommerceLab — Design Principles (layers, cohesion, coupling, SOLID)

Status: DESIGN NOTES v1. Taught in Phase 1, practised in Phase 3 and 4.
These are guidelines, not laws. Do not add an interface or class "because
SOLID says so". Add it when it solves a real problem.

## 1. Layered architecture inside a module

```text
Controller  ->  Service  ->  Repository  ->  Database
```

| Layer | Job | Must NOT |
|---|---|---|
| Controller | Receive the HTTP request, check input shape, find who is calling, call one service method, shape the response | Hold business rules, talk to the database |
| Service | Business rules and coordination (for example "an order can be cancelled only before pickup") | Know about HTTP, build JSON |
| Repository | Read and write the database | Hold business rules |

Rules:
1. Calls go **downward only**. A repository never calls a service.
2. Data crossing the API boundary is a **DTO**, not a database entity.
3. Every business rule lives in **one** place (the service), so every entry point
   (customer API, support API, scheduled job) follows the same rule.

Example, "cancel order": the controller reads `orderNumber` and the caller;
the service checks ownership, checks that no shipment is picked up, changes the
statuses and publishes `OrderCancelled`; the repository loads and saves.

## 2. Cohesion and coupling

- **Cohesion:** how well the things *inside* one unit belong together. Aim high.
  (A cutlery drawer holds only cutlery. A junk drawer holds everything.)
- **Coupling:** how much one unit *depends on* others. Aim low.
  (A plug and socket: you can swap the lamp without rewiring the house.)

| In CommerceLab | Verdict |
|---|---|
| `order` module owns only order rules | High cohesion |
| An `OrderService` that also verifies OTPs and sends emails | Low cohesion: split it |
| `order` reading the `inventory` table directly | Tight coupling |
| `order` calling `inventory.reserve(...)` | Looser: depends on a public method |
| `payment` publishing an event that `order` listens to | Loosest: no dependency at all |

Our module boundary rules exist to keep **cohesion high and coupling low**.

## 3. SOLID

| Letter | Principle | Plain meaning | CommerceLab example |
|---|---|---|---|
| S | Single Responsibility | A class has one reason to change | `OrderService` coordinates orders. Price maths lives in `OrderPricingCalculator`. Order numbers come from `OrderNumberGenerator`. |
| O | Open/Closed | Add new behaviour by adding code, not by editing working code | New payment method (UPI, card, wallet) is a new class, and checkout is untouched (Strategy pattern) |
| L | Liskov Substitution | A replacement must really work wherever the original did | `SimulatedPaymentGateway` and a future `RazorpayGateway` both keep the same promises. A version that throws "not supported" for `initiate` breaks the contract. |
| I | Interface Segregation | Do not force a caller to depend on things it does not use | `cart` only needs "is this variant available?", not receive/adjust stock. Give it a small query interface. |
| D | Dependency Inversion | Depend on a contract, not on a specific class | `OrderService` depends on the `PaymentGateway` interface. Spring supplies the real object (dependency injection). |

Caution (from the project rules): do not create an interface for every class.
Create one when there are, or will clearly be, several implementations, or when
a module boundary needs a contract.

## 4. Where this shows up later

- Phase 3: you write the classes and enums (state machines), Strategy and State.
- Phase 4: Spring does the wiring (dependency inversion in practice).
- Phase 13: loose coupling makes unit tests with mocks possible.
- Phase 15: low coupling is what lets a module become a microservice.
