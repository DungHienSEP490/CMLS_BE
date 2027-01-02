# Specification

## When to use it

- Use Spring Data JPA `Specification<T>` for dynamic search, list, or export
  queries where the active conditions depend on optional inputs or need to
  be combined at runtime.
- Use a derived query or JPQL for fixed lookups. Keep fixed query shapes
  simple in the repository.

## Where it belongs

- Put the class in the owning module's `service/` package and name it with
  the `Specification` suffix, for example `CustomerSpecification`.
- The service validates filter values, determines the required data scope,
  and builds `Pageable`. The specification builds predicates. The repository
  executes the query through `JpaSpecificationExecutor<T>`.
- Keep specification classes stateless. They MUST NOT call repositories,
  map DTOs, or decide which permissions the caller has. Pass typed filter
  values and server-derived scope into the query as appropriate.

## Build the predicates

- Start with a named `Predicate` from `criteriaBuilder.conjunction()` when
  optional filters are combined with `AND`. Add each present condition with
  `criteriaBuilder.and(...)` and return the combined predicate directly.
  Use explicit grouping when combining `AND` and `OR`.
- Do not accumulate predicates in an `ArrayList` for this pattern. Avoid
  returning `predicates.get(0)` or converting with `toArray(new Predicate[0])`.
- Keep mandatory scope predicates in the query even when every optional
  filter is empty. Combine required scope with optional filters using `AND`,
  including when the optional filters contain an `OR` group.
- Test empty filters, filters used individually and together, and restricted
  scope if the search is access-controlled.

```java
package com.fpt.cmls.modules.customer.service;

import com.fpt.cmls.modules.customer.model.entity.Customer;
import com.fpt.cmls.modules.customer.model.enums.CustomerStatus;
import com.fpt.cmls.modules.customer.model.enums.CustomerTier;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

public final class CustomerSpecification {

    private CustomerSpecification() {
    }

    public static Specification<Customer> matchesFilters(CustomerStatus status, CustomerTier tier) {
        return (root, query, criteriaBuilder) -> {
            Predicate predicate = criteriaBuilder.conjunction();

            if (status != null) {
                predicate = criteriaBuilder.and(predicate, criteriaBuilder.equal(root.get("status"), status));
            }

            if (tier != null) {
                predicate = criteriaBuilder.and(predicate, criteriaBuilder.equal(root.get("tier"), tier));
            }

            return predicate;
        };
    }
}
```

See the [Spring Data JPA specification reference](https://docs.spring.io/spring-data/jpa/reference/jpa/specifications.html).
