package com.festdescans.api.application.fakes;

import com.festdescans.api.application.port.out.AdminUserRepository;
import com.festdescans.api.application.port.out.ContactRepository;
import com.festdescans.api.application.port.out.FaqRepository;
import com.festdescans.api.application.port.out.NotificationRecipientRepository;
import com.festdescans.api.application.port.out.ProductRepository;
import com.festdescans.api.domain.admin.AdminUser;
import com.festdescans.api.domain.contact.ContactRequest;
import com.festdescans.api.domain.faq.Faq;
import com.festdescans.api.domain.notification.NotificationRecipient;
import com.festdescans.api.domain.notification.RecipientAlreadyExistsException;
import com.festdescans.api.domain.product.Product;
import com.festdescans.api.domain.product.ProductFilter;
import com.festdescans.api.domain.shared.Page;
import com.festdescans.api.domain.shared.PageRequest;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * In-memory stand-in for PostgreSQL implementing every repository port, with the same ordering and
 * foreign-key rules as the real adapter. Tests seed it directly through the public maps.
 */
public final class InMemoryDatabase {

    public final Map<String, Product> products = new LinkedHashMap<>();
    public final Map<String, ContactRequest> contacts = new LinkedHashMap<>();
    public final Map<String, AdminUser> admins = new LinkedHashMap<>();
    public final Map<String, NotificationRecipient> recipients = new LinkedHashMap<>();
    public final Map<String, Faq> faqs = new LinkedHashMap<>();

    public final ProductRepository productRepository = new Products();
    public final ContactRepository contactRepository = new Contacts();
    public final AdminUserRepository adminUserRepository = new Admins();
    public final NotificationRecipientRepository recipientRepository = new Recipients();
    public final FaqRepository faqRepository = new Faqs();

    public void clear() {
        products.clear();
        contacts.clear();
        admins.clear();
        recipients.clear();
        faqs.clear();
    }

    private static <T> Page<T> page(Collection<T> rows, Predicate<T> filter, Comparator<T> order, PageRequest page) {
        List<T> matching = rows.stream().filter(filter).sorted(order).toList();
        List<T> slice = matching.stream().skip(page.offset()).limit(page.pageSize()).toList();
        return new Page<>(slice, matching.size(), page.page(), page.pageSize());
    }

    private final class Products implements ProductRepository {

        private static final Comparator<Product> NEWEST = Comparator.comparing(Product::createdAt).reversed();

        @Override
        public Page<Product> findCatalogPage(ProductFilter filter, PageRequest page) {
            Predicate<Product> matches = p -> (filter.category() == null || p.category() == filter.category())
                    && (!filter.featuredOnly() || p.featured());
            Comparator<Product> order = Comparator.comparing(Product::featured).reversed().thenComparing(NEWEST);
            return page(products.values(), matches, order, page);
        }

        @Override
        public Page<Product> findPage(PageRequest page) {
            return page(products.values(), p -> true, NEWEST, page);
        }

        @Override
        public Optional<Product> findById(String id) {
            return Optional.ofNullable(products.get(id));
        }

        @Override
        public Optional<Product> findByIdOrSlug(String idOrSlug) {
            return products.values().stream()
                    .filter(p -> p.id().equals(idOrSlug) || p.slug().equals(idOrSlug))
                    .findFirst();
        }

        @Override
        public Optional<Product> findBySlug(String slug) {
            return products.values().stream().filter(p -> p.slug().equals(slug)).findFirst();
        }

        @Override
        public Product save(Product product) {
            products.put(product.id(), product);
            return product;
        }

        @Override
        public boolean deleteById(String id) {
            return products.remove(id) != null;
        }
    }

    private final class Contacts implements ContactRepository {

        @Override
        public Page<ContactRequest> findPage(Boolean read, PageRequest page) {
            return page(contacts.values(), c -> read == null || c.read() == read,
                    Comparator.comparing(ContactRequest::createdAt).reversed(), page);
        }

        @Override
        public Optional<ContactRequest> findById(String id) {
            return Optional.ofNullable(contacts.get(id));
        }

        @Override
        public ContactRequest save(ContactRequest contact) {
            contacts.put(contact.id(), contact);
            return contact;
        }

        @Override
        public boolean deleteById(String id) {
            return contacts.remove(id) != null;
        }
    }

    private final class Recipients implements NotificationRecipientRepository {

        @Override
        public List<NotificationRecipient> findAll() {
            return recipients.values().stream()
                    .sorted(Comparator.comparing(NotificationRecipient::createdAt).thenComparing(NotificationRecipient::id))
                    .toList();
        }

        @Override
        public boolean existsByEmail(String email) {
            return recipients.values().stream().anyMatch(r -> r.email().equals(email));
        }

        @Override
        public NotificationRecipient save(NotificationRecipient recipient) {
            if (recipients.values().stream().anyMatch(r -> r.email().equals(recipient.email())
                    && !r.id().equals(recipient.id()))) {
                throw new RecipientAlreadyExistsException(recipient.email()); // the unique index
            }
            recipients.put(recipient.id(), recipient);
            return recipient;
        }

        @Override
        public boolean deleteById(String id) {
            return recipients.remove(id) != null;
        }
    }

    private final class Faqs implements FaqRepository {

        @Override
        public List<Faq> findAll() {
            return faqs.values().stream()
                    .sorted(Comparator.comparingInt(Faq::position).thenComparing(Faq::createdAt))
                    .toList();
        }

        @Override
        public Optional<Faq> findById(String id) {
            return Optional.ofNullable(faqs.get(id));
        }

        @Override
        public Faq save(Faq faq) {
            faqs.put(faq.id(), faq);
            return faq;
        }

        @Override
        public void saveAll(List<Faq> list) {
            list.forEach(this::save);
        }

        @Override
        public boolean deleteById(String id) {
            return faqs.remove(id) != null;
        }
    }

    private final class Admins implements AdminUserRepository {

        @Override
        public Optional<AdminUser> findByEmail(String email) {
            return admins.values().stream().filter(a -> a.email().equals(email)).findFirst();
        }

        @Override
        public Optional<AdminUser> findById(String id) {
            return Optional.ofNullable(admins.get(id));
        }

        @Override
        public List<AdminUser> findAll() {
            return admins.values().stream().sorted(Comparator.comparing(AdminUser::createdAt)).toList();
        }

        @Override
        public AdminUser save(AdminUser user) {
            admins.put(user.id(), user);
            return user;
        }

        @Override
        public boolean deleteById(String id) {
            return admins.remove(id) != null;
        }
    }
}
