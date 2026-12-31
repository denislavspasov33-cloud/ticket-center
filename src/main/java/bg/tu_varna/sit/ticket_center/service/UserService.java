package bg.tu_varna.sit.ticket_center.service;

import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.model.dto.request.CreateClientForm;
import bg.tu_varna.sit.ticket_center.model.dto.request.PasswordForm;
import bg.tu_varna.sit.ticket_center.model.dto.request.ProfileForm;
import bg.tu_varna.sit.ticket_center.model.dto.response.ClientResponse;
import bg.tu_varna.sit.ticket_center.model.dto.response.RatingResponse;

import java.util.List;

public interface UserService {

    /** Създава организатор или разпространител (само администратор). */
    ClientResponse createClient(CreateClientForm form);

    ClientResponse updateClient(Long id, ProfileForm form);

    void setEnabled(Long id, boolean enabled);

    void resetPassword(Long id, String newPassword);

    List<ClientResponse> findOrganizers();

    List<ClientResponse> findDistributors();

    /** Активните разпространители, от които организаторът избира при създаване на събитие. */
    List<ClientResponse> findActiveDistributors();

    ClientResponse getClient(Long id);

    ClientResponse getDistributor(Long id);

    List<RatingResponse> findRatings(Long distributorId);

    ClientResponse updateOwnProfile(ProfileForm form, AppUserPrincipal actor);

    void changeOwnPassword(PasswordForm form, AppUserPrincipal actor);
}
