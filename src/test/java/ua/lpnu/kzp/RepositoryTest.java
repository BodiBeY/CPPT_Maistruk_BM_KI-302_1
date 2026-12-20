package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

/** Перевіряє параметризоване сховище {@link Repository}. */
class RepositoryTest {

    private static Repository<Parcel> sample() {
        Repository<Parcel> repository = new Repository<>();
        repository.add(Parcel.of("UA-1", 1.0, "Львів", 1, false, ParcelStatus.IN_TRANSIT));
        repository.add(Parcel.of("UA-2", 2.0, "Київ", 2, true, ParcelStatus.DELIVERED));
        repository.add(Parcel.of("UA-3", 3.0, "Львів", 3, false, ParcelStatus.IN_TRANSIT));
        return repository;
    }

    @Test
    void addAllKeepsOrder() {
        Repository<Parcel> repository = sample();
        assertEquals(3, repository.size());
        assertEquals(List.of("UA-1", "UA-2", "UA-3"),
                repository.all().stream().map(Parcel::getId).toList());
    }

    @Test
    void findUsesPredicate() {
        List<Parcel> lviv = sample().find(parcel -> parcel.getCity().equals("Львів"));
        assertEquals(List.of("UA-1", "UA-3"), lviv.stream().map(Parcel::getId).toList());
        assertEquals(List.of(), sample().find(parcel -> parcel.getWeightKg() > 100));
    }

    @Test
    void findAcceptsPredicateOfSupertype() {
        // Predicate<? super T>: умова над Object підходить для Repository<Parcel>.
        Predicate<Object> any = item -> true;
        assertEquals(3, sample().find(any).size());
    }

    @Test
    void snapshotIsUnmodifiableAndDetached() {
        Repository<Parcel> repository = sample();
        List<Parcel> snapshot = repository.all();
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add(snapshot.get(0)));
        repository.add(Parcel.of("UA-4", 4.0, "Одеса", 4, false));
        // Знімок не змінився після додавання до сховища.
        assertEquals(3, snapshot.size());
        assertEquals(4, repository.size());
    }

    @Test
    void worksWithAnyType() {
        Repository<String> strings = new Repository<>();
        strings.add("a");
        strings.add("bb");
        assertEquals(List.of("bb"), strings.find(text -> text.length() == 2));
    }

    @Test
    void rejectsNullItemAndCondition() {
        Repository<String> repository = new Repository<>();
        assertThrows(NullPointerException.class, () -> repository.add(null));
        assertThrows(NullPointerException.class, () -> repository.find(null));
        assertEquals(0, repository.size());
    }
}
