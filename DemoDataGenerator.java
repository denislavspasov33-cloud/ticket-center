package bg.tu_varna.sit.ticket_center.demo;

import bg.tu_varna.sit.ticket_center.demo.DemoData.*;
import bg.tu_varna.sit.ticket_center.model.enums.EventStatus;
import bg.tu_varna.sit.ticket_center.model.enums.EventType;
import bg.tu_varna.sit.ticket_center.model.enums.RequestStatus;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Генерира две години история и няколко предстоящи събития. Търсенето зависи от вида, цената,
 * деня, сезона, града и разпространителите, плюс случайност. При едно и също начало (seed)
 * и дата резултатът е един и същ.
 */
public class DemoDataGenerator {

    private static final int HISTORY_DAYS = 730;
    private static final int BUYERS = 1500;

    /** Каталог по вид: базово търсене, обичайна цена, брой места, скорост на продажбите, заглавия. */
    private record Kind(double demand, double price, int minSeats, int maxSeats, double lateness,
                        List<String> titles) {
    }

    private static final Map<EventType, Kind> KINDS = new EnumMap<>(Map.of(
            EventType.CONCERT, new Kind(0.75, 28, 120, 320, 1.5, List.of(
                    "Джаз вечер под звездите", "Акустична вечер", "Симфоничен концерт „Годишните времена“",
                    "Рок вечер на морето", "Фолклорен концерт „Седенки“", "Коледен концерт", "Блус в клуба",
                    "Концерт на градския хор", "Вечер на филмовата музика")),
            EventType.THEATRE, new Kind(0.35, 14, 80, 200, 1.9, List.of(
                    "Хамлет", "Ревизор", "Криворазбраната цивилизация", "Вишнева градина", "Службогонци",
                    "Укротяване на опърничавата", "Когато гръм удари", "Много шум за нищо")),
            EventType.FESTIVAL, new Kind(0.6, 35, 220, 400, 1.4, List.of(
                    "Фестивал на улицата", "Фестивал на виното и музиката", "Морски фестивал",
                    "Фестивал на светлините", "Есенен артфест", "Фестивал на занаятите")),
            EventType.SPORT, new Kind(0.45, 12, 150, 350, 2.2, List.of(
                    "Турнир по волейбол „Купа Черно море“", "Баскетболно дерби", "Гала вечер по бокс",
                    "Турнир по художествена гимнастика", "Хандбален финал", "Открит турнир по тенис на маса")),
            EventType.CONFERENCE, new Kind(-0.1, 50, 60, 160, 1.2, List.of(
                    "Конференция „Java дни“", "Форум за изкуствен интелект", "Маркетинг среща",
                    "Конференция по киберсигурност", "Форум за дигитално образование", "Стартъп ден")),
            EventType.CINEMA, new Kind(0.05, 8, 60, 120, 2.6, List.of(
                    "Нощ на късометражното кино", "Българска класика на голям екран", "Кино на открито",
                    "Маратон документални филми", "Седмица на европейското кино"))));

    private record Place(String city, double effect, List<String> venues) {
    }

    private static final List<Place> PLACES = List.of(
            new Place("Варна", 0.25, List.of("Летен театър", "Дворец на културата и спорта", "Градска галерия")),
            new Place("София", 0.35, List.of("Зала 3, НДК", "Клуб „Сцена 7“", "Зала „Универсиада“")),
            new Place("Пловдив", 0.15, List.of("Дом на културата", "Античен театър", "Експо зала")),
            new Place("Бургас", 0.0, List.of("Летен театър", "Културен център „Морско казино“")),
            new Place("Русе", -0.3, List.of("Доходно здание", "Културен център")));

    private static final List<Client> ORGANIZERS = List.of(
            new Client("Мария Стоянова", "Черно море Ивентс", "Варна",
                    "Концерти и фестивали по морето.", 6),
            new Client("Петър Илиев", "Сцена и Звук", "София",
                    "Театрални турнета и камерни концерти.", 5),
            new Client("Десислава Колева", "Спорт Плюс", "Пловдив",
                    "Спортни турнири и гала вечери.", 7),
            new Client("Николай Ангелов", "Форум Академия", "София",
                    "Конференции и професионални срещи.", 8));

    /** Умението и силните видове са скрити за модела - той ги научава от продажбите. */
    private record Seller(Client client, double skill, Set<EventType> strong) {
    }

    private static final List<Seller> SELLERS = List.of(
            new Seller(new Client("Иван Георгиев", "Морски билети", "Варна",
                    "Каси в центъра и онлайн продажби за Североизтока.", 6), 0.35,
                    EnumSet.of(EventType.CONCERT, EventType.FESTIVAL)),
            new Seller(new Client("Елена Димитрова", "Билет Експрес", "София",
                    "Национална мрежа от каси.", 9), 0.55,
                    EnumSet.of(EventType.CONCERT, EventType.SPORT)),
            new Seller(new Client("Стефан Попов", "Театрална каса", "Пловдив",
                    "Специализирани в театър и опера.", 5), 0.1, EnumSet.of(EventType.THEATRE)),
            new Seller(new Client("Ралица Маринова", "Арена Тикет", "София",
                    "Спортни събития и абонаментни карти.", 7), 0.15, EnumSet.of(EventType.SPORT)),
            new Seller(new Client("Димитър Христов", "Бизнес Форум", "София",
                    "Корпоративни клиенти и групови записвания.", 10), 0.0, EnumSet.of(EventType.CONFERENCE)),
            new Seller(new Client("Анна Василева", "Кино Пас", "Бургас",
                    "Билети за кино и културни събития.", 4), -0.1,
                    EnumSet.of(EventType.CINEMA, EventType.THEATRE)),
            new Seller(new Client("Георги Тодоров", "Фест Точка", "Варна",
                    "Мобилни каси по фестивали.", 8), 0.05, EnumSet.of(EventType.FESTIVAL)),
            new Seller(new Client("Калина Русева", "Градски каси", "Русе",
                    "Каси в библиотеки и читалища.", 3), -0.45, EnumSet.noneOf(EventType.class)),
            new Seller(new Client("Борис Николов", "Последен ред", "Бургас",
                    "Билети в последния момент.", 5), -0.6, EnumSet.noneOf(EventType.class)));

    private static final List<String> FIRST_NAMES = List.of("Иван", "Мария", "Георги", "Елена", "Димитър", "Ана",
            "Николай", "Виктория", "Петър", "Радостина", "Стоян", "Габриела", "Кристиян", "Йоана", "Мартин",
            "Теодора", "Александър", "Силвия", "Борис", "Ивелина");
    private static final List<String> LAST_ROOTS = List.of("Иванов", "Петров", "Георгиев", "Димитров", "Николов",
            "Стоянов", "Тодоров", "Илиев", "Ангелов", "Колев", "Маринов", "Василев", "Христов", "Атанасов", "Попов");
    private static final List<String> GOOD_COMMENTS = List.of("Много добра комуникация и бързи продажби.",
            "Отлична работа, ще работим пак.", "Билетите свършиха предсрочно.");
    private static final List<String> BAD_COMMENTS = List.of("Продажбите тръгнаха късно.",
            "Очаквахме повече активност.", "Бавни отговори на въпросите ни.");

    private final Random random;
    private final LocalDateTime now;

    public DemoDataGenerator(long seed, LocalDateTime now) {
        this.random = new Random(seed);
        this.now = now.truncatedTo(ChronoUnit.MINUTES);
    }

    public DemoData generate(int historyEvents) {
        List<Event> events = new ArrayList<>();
        for (int i = 0; i < historyEvents; i++) {
            LocalDate date = now.toLocalDate().minusDays(1 + (long) i * HISTORY_DAYS / historyEvents);
            events.add(pastEvent(date));
        }
        Collections.reverse(events);
        for (int days : new int[]{2, 5, 9, 13, 17, 24, 31, 40, 52, 68}) {
            events.add(upcomingEvent(days));
        }
        return new DemoData(ORGANIZERS, SELLERS.stream().map(Seller::client).toList(), buyers(), events);
    }

    private Event pastEvent(LocalDate date) {
        EventType type = pick(List.copyOf(KINDS.keySet()));
        LocalDateTime startsAt = date.atTime(startTime(type));
        LocalDateTime createdAt = startsAt.minusDays(30 + random.nextInt(46)).with(LocalTime.of(10, 0));
        Event event = simulate(type, createdAt, startsAt, startsAt);
        // Последните седмици остават без оценка, за да има какво да се оценява.
        if (date.isBefore(now.toLocalDate().minusDays(14))) {
            event.ratings().addAll(ratings(event));
        }
        return event;
    }

    private Event upcomingEvent(int daysAhead) {
        EventType type = daysAhead == 5 ? EventType.CONCERT : pick(List.copyOf(KINDS.keySet()));
        LocalDateTime startsAt = now.toLocalDate().plusDays(daysAhead).atTime(startTime(type));
        LocalDateTime createdAt = startsAt.minusDays(daysAhead + 5 + random.nextInt(30)).with(LocalTime.of(10, 0));
        return simulate(type, createdAt, startsAt, now);
    }

    private Event simulate(EventType type, LocalDateTime createdAt, LocalDateTime startsAt, LocalDateTime until) {
        Kind kind = KINDS.get(type);
        Place place = pick(PLACES);
        double priceFactor = Math.exp(random.nextGaussian() * 0.28);
        List<Category> categories = categories(type, kind, kind.price() * priceFactor);
        int capacity = categories.stream().mapToInt(Category::capacity).sum();
        List<Integer> team = team(type);

        double demand = kind.demand() + place.effect() + dateEffect(type, startsAt)
                - 1.1 * Math.log(priceFactor) - 0.45 * Math.log(capacity / 170.0)
                + teamEffect(team, type) + random.nextGaussian() * 0.4;
        int tickets = (int) Math.round(capacity / (1 + Math.exp(-demand)));

        int maxPerPerson = 4 + random.nextInt(3);
        List<Sale> sales = sales(kind, categories, team, type, tickets, createdAt, startsAt).stream()
                .filter(s -> !s.soldAt().isAfter(until)).toList();
        EventStatus status = startsAt.isAfter(now) ? EventStatus.ACTIVE : EventStatus.COMPLETED;
        List<Assignment> assignments = new ArrayList<>(team.stream()
                .map(d -> new Assignment(d, RequestStatus.ACCEPTED)).toList());
        return new Event(organizerFor(type), pick(kind.titles()), null, type, place.city(), pick(place.venues()),
                createdAt, startsAt, maxPerPerson, status, categories, assignments, sales, new ArrayList<>());
    }

    private double dateEffect(EventType type, LocalDateTime startsAt) {
        DayOfWeek day = startsAt.getDayOfWeek();
        boolean weekend = day == DayOfWeek.FRIDAY || day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
        boolean summer = startsAt.getMonthValue() >= 6 && startsAt.getMonthValue() <= 8;
        double effect = weekend ? (type == EventType.CONFERENCE ? -0.7 : 0.45) : 0;
        if (summer) {
            effect += type == EventType.FESTIVAL || type == EventType.CONCERT ? 0.35 : -0.25;
        }
        return effect;
    }

    private double skill(int seller, EventType type) {
        Seller s = SELLERS.get(seller);
        return s.skill() + (s.strong().contains(type) ? 0.6 : 0);
    }

    /** Най-силният разпространител носи най-много, всеки следващ - половината на предишния. */
    private double teamEffect(List<Integer> team, EventType type) {
        double effect = 0;
        double weight = 1;
        for (int seller : team.stream().sorted(Comparator.comparingDouble((Integer s) -> -skill(s, type))).toList()) {
            effect += weight * (skill(seller, type) + 0.25);
            weight /= 2;
        }
        return effect;
    }

    private List<Integer> team(EventType type) {
        int size = 1 + random.nextInt(3);
        List<Integer> sellers = new ArrayList<>(java.util.stream.IntStream.range(0, SELLERS.size()).boxed().toList());
        Collections.shuffle(sellers, random);
        return new ArrayList<>(sellers.subList(0, size));
    }

    private int organizerFor(EventType type) {
        if (random.nextDouble() < 0.25) {
            return random.nextInt(ORGANIZERS.size());
        }
        return switch (type) {
            case CONCERT, FESTIVAL -> 0;
            case SPORT -> 2;
            case CONFERENCE -> 3;
            default -> 1;
        };
    }

    private List<Category> categories(EventType type, Kind kind, double price) {
        int seats = kind.minSeats() + random.nextInt(kind.maxSeats() - kind.minSeats() + 1);
        if (type == EventType.FESTIVAL || type == EventType.CONFERENCE) {
            int vip = Math.max(10, seats / 8);
            return List.of(general("VIP", price * 1.8, vip), general("Стандартен", price, seats - vip));
        }
        int perRow = 10 + 2 * random.nextInt(4);
        int rows = Math.max(3, seats / perRow);
        if (type == EventType.CINEMA) {
            return List.of(seated("Салон", price, rows, perRow));
        }
        int front = Math.max(1, rows / 4);
        int back = Math.max(1, rows / 3);
        return List.of(seated(type == EventType.SPORT ? "Централна трибуна" : "Първи редове", price * 1.5, front, perRow),
                seated(type == EventType.SPORT ? "Странична трибуна" : "Партер", price, rows - front - back, perRow),
                seated(type == EventType.SPORT ? "Горни редове" : "Балкон", price * 0.7, back, perRow));
    }

    private Category seated(String name, double price, int rows, int perRow) {
        return new Category(name, roundPrice(price), true, rows, perRow, rows * perRow);
    }

    private Category general(String name, double price, int capacity) {
        return new Category(name, roundPrice(price), false, 0, 0, capacity);
    }

    private double roundPrice(double price) {
        return Math.max(2, Math.round(price * 2) / 2.0);
    }

    private List<Sale> sales(Kind kind, List<Category> categories, List<Integer> team, EventType type, int tickets,
                             LocalDateTime createdAt, LocalDateTime startsAt) {
        List<LocalDateTime> moments = new ArrayList<>();
        List<Integer> sizes = new ArrayList<>();
        double lateness = kind.lateness() * Math.exp(random.nextGaussian() * 0.15);
        long window = ChronoUnit.MINUTES.between(createdAt, startsAt) - 60;
        for (int left = tickets; left > 0; ) {
            int size = Math.min(left, 1 + random.nextInt(4));
            sizes.add(size);
            moments.add(createdAt.plusMinutes((long) (window * Math.pow(random.nextDouble(), 1 / lateness))));
            left -= size;
        }
        Collections.sort(moments);

        // Местата се раздават поред във всеки вид, а видът се избира според броя свободни места.
        int[] used = new int[categories.size()];
        int buyer = random.nextInt(BUYERS);
        List<Sale> sales = new ArrayList<>();
        for (int i = 0; i < moments.size(); i++) {
            List<Seat> seats = new ArrayList<>();
            int category = pickCategory(categories, used, sizes.get(i));
            for (int n = 0; n < sizes.get(i); n++) {
                if (used[category] == categories.get(category).capacity()) {
                    category = pickCategory(categories, used, 1);
                }
                Category c = categories.get(category);
                int position = used[category]++;
                seats.add(c.seated() ? new Seat(category, position / c.perRow() + 1, position % c.perRow() + 1)
                        : new Seat(category, null, null));
            }
            sales.add(new Sale(pickSeller(team, type), (buyer + i) % BUYERS, moments.get(i), seats));
        }
        return sales;
    }

    private int pickCategory(List<Category> categories, int[] used, int needed) {
        List<Integer> options = new ArrayList<>();
        for (int i = 0; i < used.length; i++) {
            int free = categories.get(i).capacity() - used[i];
            for (int k = 0; k < free && free >= needed; k += 5) {
                options.add(i);
            }
        }
        return options.isEmpty() && needed > 1 ? pickCategory(categories, used, 1) : pick(options);
    }

    private int pickSeller(List<Integer> team, EventType type) {
        double total = team.stream().mapToDouble(s -> Math.exp(skill(s, type))).sum();
        double point = random.nextDouble() * total;
        for (int seller : team) {
            point -= Math.exp(skill(seller, type));
            if (point <= 0) {
                return seller;
            }
        }
        return team.getLast();
    }

    private List<Rating> ratings(Event event) {
        List<Rating> ratings = new ArrayList<>();
        for (Assignment assignment : event.assignments()) {
            if (random.nextDouble() < 0.8) {
                double raw = 3.4 + 1.6 * skill(assignment.distributor(), event.type()) + random.nextGaussian() * 0.7;
                int score = (int) Math.max(1, Math.min(5, Math.round(raw)));
                String comment = random.nextDouble() < 0.4 ? null
                        : score >= 4 ? pick(GOOD_COMMENTS) : score <= 2 ? pick(BAD_COMMENTS) : null;
                ratings.add(new Rating(assignment.distributor(), score, comment,
                        event.startsAt().plusDays(1 + random.nextInt(5))));
            }
        }
        return ratings;
    }

    private LocalTime startTime(EventType type) {
        return switch (type) {
            case CONFERENCE -> LocalTime.of(9, 30);
            case SPORT -> LocalTime.of(18, 0);
            case FESTIVAL -> LocalTime.of(17, 0);
            case CINEMA -> LocalTime.of(20, 30);
            default -> LocalTime.of(19, 0);
        };
    }

    private List<Buyer> buyers() {
        List<Buyer> buyers = new ArrayList<>();
        for (int i = 0; i < BUYERS; i++) {
            String first = FIRST_NAMES.get(i % FIRST_NAMES.size());
            String last = LAST_ROOTS.get(i / FIRST_NAMES.size() % LAST_ROOTS.size());
            boolean female = first.endsWith("а") || first.endsWith("я");
            buyers.add(new Buyer(first + " " + last + (female ? "а" : ""), "kupuvach%04d@example.com".formatted(i + 1),
                    "+359 88 %03d %04d".formatted(100 + i % 900, i)));
        }
        return buyers;
    }

    private <T> T pick(List<T> options) {
        return options.get(random.nextInt(options.size()));
    }
}
