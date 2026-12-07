# Android Architecture Blueprint

No Android source/dependencies exist. Candidate packages:

    com.driveverse
      app/                  Application, Hilt, navigation, theme
      core/model/           Platform-free value types
      core/domain/          Use cases and repository interfaces
      core/data/            Room, Firebase and provider adapters
      core/ui/              Accessible reusable components
      feature/{name}/       Compose route, ViewModel, state/actions
      platform/location/    Permission-aware location adapter
      platform/notification/Local notification adapter

Compose renders immutable state and emits actions. ViewModels use lifecycle-aware Flow and domain use cases. Domain owns policy and avoids Android/Firebase types. Repositories expose typed errors and local fallbacks. Use Hilt constructor injection; cancel work on trip exit and detach listeners. Isolate private account cache on logout. Test through adapter fakes.
