# CommerceLab — Design Patterns Overview

Status: DESIGN NOTES v1. The code snippets in chat were illustrations only.
Real classes are written in Phase 3 and later. Use a pattern only when you have
the problem it solves.

## Patterns planned for CommerceLab

| Pattern | Problem it solves | Where in CommerceLab | Phase |
|---|---|---|---|
| Strategy | Many ways to do one job, chosen at run time | Shipping fee rules, payment methods, partner commission rules | 3 |
| State (as enum with allowed moves) | Behaviour and allowed moves depend on status | Order, payment, shipment, return, trip status moves (see STATE_MACHINES.md) | 3 |
| Builder | Objects with many fields are hard to create | Order from cart, API response objects | 3 |
| Factory | Hide which class gets created | Pick the shipping/payment/notification strategy by name | 3 |
| Observer | "When X happens, tell whoever cares" | Spring events (`@EventListener`), later Kafka | 3, 4 |
| Adapter | Make a different-shaped thing fit your contract | Real payment gateway behind our `PaymentGateway` interface | 3 |
| Decorator | Add behaviour around a class without changing it | Caching around product lookups | 9, 12 |
| Facade | One simple front door over a complicated process | Checkout coordinating cart, stock, payment, order | 12 |
| Chain of Responsibility | Pass a request through a series of checks | Checkout validation steps | 12 |
| Specification | Combine search conditions flexibly | Product search filters | 5, 12 |
| Template Method | Same steps, different details | Report generation | 12 |

Used by Spring itself: Singleton (one shared object per class by default, so
services must not hold per-request data in fields) and Dependency Injection.

## Strategy example (shipping fee)

- Standard: 40, free when the order total is 500 or more.
- Express: always 99.

| Order total | Strategy | Fee |
|---|---|---|
| 450 | Standard | 40 |
| 800 | Standard | 0 |
| 450 | Express | 99 |

Contract: `ShippingFeeStrategy.feeFor(orderTotal)`. One class per rule. Adding a
new delivery type adds one class and edits nothing that already works (Open/Closed).

## State: our simplification

Use an enum per status type with a `canMoveTo(next)` method that mirrors the
tables in STATE_MACHINES.md. Move to one-class-per-state only if each status
needs different behaviour, not just different allowed moves.

## When NOT to use a pattern

- One implementation and no plan for a second: no Strategy.
- A simple two-branch `if`: no pattern.
- If you cannot name the problem it solves: do not add it.
