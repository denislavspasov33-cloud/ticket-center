package bg.tu_varna.sit.ticket_center.service;

import bg.tu_varna.sit.ticket_center.model.dto.response.ClientResponse;
import bg.tu_varna.sit.ticket_center.model.dto.response.RatingSummary;
import bg.tu_varna.sit.ticket_center.model.entity.Client;
import bg.tu_varna.sit.ticket_center.model.entity.Distributor;
import bg.tu_varna.sit.ticket_center.repository.RatingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Преобразува организатори и разпространители в отговор, като добавя рейтинга. */
@Component
@RequiredArgsConstructor
public class ClientMapper {

    private final RatingRepository ratingRepository;

    public List<ClientResponse> toResponses(Collection<? extends Client> clients) {
        Map<Long, RatingSummary> ratings = ratings(clients.stream()
                .filter(Distributor.class::isInstance).map(Client::getId).toList());
        return clients.stream()
                .map(c -> toResponse(c, ratings.getOrDefault(c.getId(), RatingSummary.NONE)))
                .toList();
    }

    public ClientResponse toResponse(Client client) {
        return toResponses(List.of(client)).getFirst();
    }

    public Map<Long, RatingSummary> ratings(Collection<Long> distributorIds) {
        Map<Long, RatingSummary> result = new HashMap<>();
        if (!distributorIds.isEmpty()) {
            ratingRepository.averageFor(distributorIds).forEach(a ->
                    result.put(a.getDistributorId(), new RatingSummary(a.getAverage(), a.getCount())));
        }
        return result;
    }

    private ClientResponse toResponse(Client c, RatingSummary rating) {
        return new ClientResponse(c.getId(), c.getRole(), c.getUsername(), c.getFullName(), c.getEmail(),
                c.getPhone(), c.getCompanyName(), c.getEik(), c.getCity(), c.getDescription(),
                c.getHonorariumPercent(), c.isEnabled(), c.getCreatedAt(), rating);
    }
}
