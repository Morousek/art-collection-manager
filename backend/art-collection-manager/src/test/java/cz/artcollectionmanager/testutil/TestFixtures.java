package cz.artcollectionmanager.testutil;

import cz.artcollectionmanager.feature.account.model.Invitation;
import cz.artcollectionmanager.feature.account.model.Organization;
import cz.artcollectionmanager.feature.account.model.OrganizationType;
import cz.artcollectionmanager.feature.account.model.Role;
import cz.artcollectionmanager.feature.account.model.User;
import cz.artcollectionmanager.feature.collection.model.Collection;
import cz.artcollectionmanager.feature.collection.model.CollectionType;
import cz.artcollectionmanager.feature.counterparty.model.Counterparty;
import cz.artcollectionmanager.feature.counterparty.model.CounterpartyType;
import cz.artcollectionmanager.feature.creator.model.Creator;
import cz.artcollectionmanager.feature.creator.model.CreatorType;
import cz.artcollectionmanager.feature.item.model.Item;
import cz.artcollectionmanager.feature.item.model.ItemPhoto;
import cz.artcollectionmanager.feature.loan.model.Loan;
import cz.artcollectionmanager.feature.loan.model.LoanItem;
import cz.artcollectionmanager.feature.loan.model.LoanType;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Factory methods for test entities. All builders use sensible defaults so individual tests
 * only need to override the fields they care about.
 *
 * IDs are NOT pre-set — tests should persist via repositories, letting Hibernate generate UUIDs.
 */
public final class TestFixtures {

    private static final AtomicInteger COUNTER = new AtomicInteger();

    private TestFixtures() {
    }

    private static int next() {
        return COUNTER.incrementAndGet();
    }

    public static Organization organization() {
        return Organization.builder()
                .name("Galerie " + next())
                .type(OrganizationType.ORGANIZATION)
                .build();
    }

    public static User user() {
        int n = next();
        return User.builder()
                .email("user" + n + "@example.com")
                .passwordHash("$2a$bcrypt-hash")
                .firstName("First" + n)
                .lastName("Last" + n)
                .emailVerified(true)
                .build();
    }

    public static Collection collection(UUID organizationId) {
        return Collection.builder()
                .name("Sbírka " + next())
                .type(CollectionType.ARTWORK)
                .organizationId(organizationId)
                .build();
    }

    public static Collection subCollection(Collection parent) {
        return Collection.builder()
                .name("Podsbírka " + next())
                .type(parent.getType())
                .organizationId(parent.getOrganizationId())
                .parent(parent)
                .rootCollectionId(parent.getRootCollectionId())
                .build();
    }

    public static Item item(UUID organizationId, Collection collection) {
        return Item.builder()
                .organizationId(organizationId)
                .collection(collection)
                .name("Item " + next())
                .customValues(new HashMap<>())
                .build();
    }

    public static Item itemWithName(UUID organizationId, Collection collection, String name) {
        return Item.builder()
                .organizationId(organizationId)
                .collection(collection)
                .name(name)
                .customValues(new HashMap<>())
                .build();
    }

    public static ItemPhoto photo(Item item, int position) {
        return ItemPhoto.builder()
                .item(item)
                .organizationId(item.getOrganizationId())
                .storageKey("photos/" + item.getId() + "/p" + position)
                .originalName("photo.jpg")
                .contentType("image/jpeg")
                .sizeBytes(1024L)
                .position(position)
                .build();
    }

    public static Counterparty counterparty(UUID organizationId) {
        return Counterparty.builder()
                .organizationId(organizationId)
                .name("Counterparty " + next())
                .type(CounterpartyType.ORGANIZATION)
                .build();
    }

    public static Creator creator(UUID organizationId, String displayName) {
        return Creator.builder()
                .organizationId(organizationId)
                .name(displayName)
                .type(CreatorType.INDIVIDUAL)
                .build();
    }

    public static Loan loan(UUID organizationId, Counterparty counterparty, LoanType type,
                             LocalDate loanedAt, LocalDate expectedReturnAt, LocalDate returnedAt) {
        return Loan.builder()
                .organizationId(organizationId)
                .counterparty(counterparty)
                .loanType(type)
                .loanedAt(loanedAt)
                .expectedReturnAt(expectedReturnAt)
                .returnedAt(returnedAt)
                .items(new ArrayList<>())
                .build();
    }

    public static LoanItem loanItem(Loan loan, Item item, LocalDate returnedAt) {
        return LoanItem.builder()
                .loan(loan)
                .item(item)
                .returnedAt(returnedAt)
                .build();
    }

    public static Invitation invitation(Organization organization, String email, Role role,
                                         boolean used, Instant expiresAt) {
        return Invitation.builder()
                .organization(organization)
                .email(email)
                .role(role)
                .tokenHash("hash-" + UUID.randomUUID())
                .used(used)
                .expiresAt(expiresAt)
                .build();
    }
}
