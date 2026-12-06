# Diagram Kelas (UML) — SIGMA-PC

```mermaid
classDiagram
    class PrologExportable {
        <<interface>>
        +toPrologFacts() List~String~
    }

    class Component {
        <<abstract>>
        -String id
        -String name
        -String category
        -long buyPrice
        -long sellPrice
        -int qtyAvailable
        -int qtyReserved
        -int qtySold
        -int minStock
        +margin() long
        +stockIn(qty int)
        +sell(qty int)
        +reserve(qty int)
        +getSpecSummary()* String
    }

    class CpuComponent {
        -String socket
        -int tdp
        -List~String~ supportedRamTypes
    }

    class MotherboardComponent {
        -String socket
        -String ramType
    }

    class RamComponent {
        -String ramType
        -int speedMhz
    }

    class PsuComponent {
        -int watt
    }

    class User {
        <<abstract>>
        -String username
        -String password
        -String role
        +canEditBuyPrice()* boolean
        +getMenu()* List~String~
    }

    class AdminUser
    class SalesUser

    class Repository~T~ {
        -Map~String,T~ items
        +add(id String, item T)
        +findById(id String) T
        +getAll() List~T~
        +remove(id String) T
    }

    class InventoryService
    class DataStore
    class ReportService
    class PrologBridge
    class ConsoleUI

    PrologExportable <|.. Component
    Component <|-- CpuComponent
    Component <|-- MotherboardComponent
    Component <|-- RamComponent
    Component <|-- PsuComponent

    User <|-- AdminUser
    User <|-- SalesUser

    InventoryService --> Repository
    InventoryService --> DataStore
    ReportService --> InventoryService
    ConsoleUI --> InventoryService
    ConsoleUI --> ReportService
    ConsoleUI --> PrologBridge
    ConsoleUI --> User
```
