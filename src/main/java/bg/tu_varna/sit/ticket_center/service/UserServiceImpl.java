package bg.tu_varna.sit.ticket_center.service;

import bg.tu_varna.sit.ticket_center.activity.Activity;
import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.exception.BusinessRuleException;
import bg.tu_varna.sit.ticket_center.exception.ResourceNotFoundException;
import bg.tu_varna.sit.ticket_center.model.dto.request.CreateClientForm;
import bg.tu_varna.sit.ticket_center.model.dto.request.PasswordForm;
import bg.tu_varna.sit.ticket_center.model.dto.request.ProfileForm;
import bg.tu_varna.sit.ticket_center.model.dto.response.ClientResponse;
import bg.tu_varna.sit.ticket_center.model.dto.response.RatingResponse;
import bg.tu_varna.sit.ticket_center.model.entity.Client;
import bg.tu_varna.sit.ticket_center.model.entity.Distributor;
import bg.tu_varna.sit.ticket_center.model.entity.Organizer;
import bg.tu_varna.sit.ticket_center.model.entity.User;
import bg.tu_varna.sit.ticket_center.repository.DistributorRepository;
import bg.tu_varna.sit.ticket_center.repository.OrganizerRepository;
import bg.tu_varna.sit.ticket_center.repository.RatingRepository;
import bg.tu_varna.sit.ticket_center.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final OrganizerRepository organizerRepository;
    private final DistributorRepository distributorRepository;
    private final RatingRepository ratingRepository;
    private final ClientMapper clientMapper;
    private final PasswordEncoder passwordEncoder;
    private final SessionRegistry sessionRegistry;
    private final ApplicationEventPublisher publisher;
    private final Clock clock;

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ClientResponse createClient(CreateClientForm form) {
        Client client = switch (form.getRole()) {
            case ORGANIZER -> new Organizer();
            case DISTRIBUTOR -> new Distributor();
            case ADMIN -> throw new BusinessRuleException("Може да се създават само организатори и разпространители.");
        };
        String username = form.getUsername().toLowerCase(Locale.ROOT);
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new BusinessRuleException("Потребителското име вече е заето.");
        }
        if (userRepository.existsByEmailIgnoreCase(form.getEmail())) {
            throw new BusinessRuleException("Вече има профил с този имейл.");
        }
        client.setUsername(username);
        client.setPasswordHash(passwordEncoder.encode(form.getPassword()));
        client.setCreatedAt(LocalDateTime.now(clock));
        applyProfile(client, form);
        userRepository.save(client);
        publisher.publishEvent(new Activity.UserCreated(client));
        return clientMapper.toResponse(client);
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ClientResponse updateClient(Long id, ProfileForm form) {
        return update(findClient(id), form);
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public void setEnabled(Long id, boolean enabled) {
        Client client = findClient(id);
        if (client.isEnabled() == enabled) {
            return;
        }
        client.setEnabled(enabled);
        if (!enabled) {
            expireSessions(client);
        }
        publisher.publishEvent(new Activity.UserStatusChanged(client));
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public void resetPassword(Long id, String newPassword) {
        Client client = findClient(id);
        client.setPasswordHash(passwordEncoder.encode(newPassword));
        expireSessions(client);
        publisher.publishEvent(new Activity.PasswordChanged(client));
    }

    @Override
    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public List<ClientResponse> findOrganizers() {
        return clientMapper.toResponses(organizerRepository.findAllByOrderByCompanyName());
    }

    @Override
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public List<ClientResponse> findDistributors() {
        return clientMapper.toResponses(distributorRepository.findAllByOrderByCompanyName());
    }

    @Override
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public List<ClientResponse> findActiveDistributors() {
        return clientMapper.toResponses(distributorRepository.findAllByEnabledTrueOrderByCompanyName());
    }

    @Override
    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN') or #id == principal.id")
    public ClientResponse getClient(Long id) {
        return clientMapper.toResponse(findClient(id));
    }

    @Override
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER') or #id == principal.id")
    public ClientResponse getDistributor(Long id) {
        return clientMapper.toResponse(distributorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Няма такъв разпространител")));
    }

    @Override
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER') or #distributorId == principal.id")
    public List<RatingResponse> findRatings(Long distributorId) {
        return ratingRepository.findTop20ByDistributorIdOrderByCreatedAtDesc(distributorId).stream()
                .map(r -> new RatingResponse(r.getEvent().getId(), r.getEvent().getTitle(),
                        r.getEvent().getOrganizer().getCompanyName(), r.getScore(), r.getComment(), r.getCreatedAt()))
                .toList();
    }

    @Override
    @PreAuthorize("hasAnyRole('ORGANIZER', 'DISTRIBUTOR')")
    public ClientResponse updateOwnProfile(ProfileForm form, AppUserPrincipal actor) {
        return update(findClient(actor.getId()), form);
    }

    @Override
    public void changeOwnPassword(PasswordForm form, AppUserPrincipal actor) {
        User user = userRepository.findById(actor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Няма такъв потребител"));
        if (!passwordEncoder.matches(form.getCurrentPassword(), user.getPasswordHash())) {
            throw new BusinessRuleException("Текущата парола не е вярна.");
        }
        user.setPasswordHash(passwordEncoder.encode(form.getNewPassword()));
        publisher.publishEvent(new Activity.PasswordChanged(user));
    }

    private ClientResponse update(Client client, ProfileForm form) {
        if (userRepository.existsByEmailIgnoreCaseAndIdNot(form.getEmail(), client.getId())) {
            throw new BusinessRuleException("Вече има профил с този имейл.");
        }
        applyProfile(client, form);
        publisher.publishEvent(new Activity.UserUpdated(client));
        return clientMapper.toResponse(client);
    }

    private void applyProfile(Client client, ProfileForm form) {
        client.setFullName(form.getFullName().trim());
        client.setEmail(form.getEmail().trim().toLowerCase(Locale.ROOT));
        client.setPhone(blankToNull(form.getPhone()));
        client.setCompanyName(form.getCompanyName().trim());
        client.setEik(blankToNull(form.getEik()));
        client.setCity(form.getCity().trim());
        client.setDescription(blankToNull(form.getDescription()));
        client.setHonorariumPercent(form.getHonorariumPercent());
    }

    private Client findClient(Long id) {
        return userRepository.findById(id)
                .filter(Client.class::isInstance).map(Client.class::cast)
                .orElseThrow(() -> new ResourceNotFoundException("Няма такъв организатор или разпространител"));
    }

    private void expireSessions(User user) {
        sessionRegistry.getAllSessions(new AppUserPrincipal(user), false)
                .forEach(SessionInformation::expireNow);
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }
}
