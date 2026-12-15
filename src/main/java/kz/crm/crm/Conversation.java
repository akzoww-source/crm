package kz.crm.crm;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

import java.time.LocalDateTime;

@Entity
public class Conversation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Client client;

    private String channel;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "channel_id")
    private Channel channelRef;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "assignee_id")
    private AppUser assignee;

    private LocalDateTime lastMessageAt = LocalDateTime.now();

    @JsonIgnore
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Client getClient() { return client; }
    public void setClient(Client client) { this.client = client; }

    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }

    public Channel getChannelRef() { return channelRef; }
    public void setChannelRef(Channel channelRef) { this.channelRef = channelRef; }

    public AppUser getAssignee() { return assignee; }
    public void setAssignee(AppUser assignee) { this.assignee = assignee; }

    @JsonProperty("assigneeId")
    public Long getAssigneeId() {
        return assignee != null ? assignee.getId() : null;
    }

    @JsonProperty("assigneeName")
    public String getAssigneeName() {
        return assignee != null ? assignee.getFullName() : null;
    }

    public LocalDateTime getLastMessageAt() { return lastMessageAt; }
    public void setLastMessageAt(LocalDateTime lastMessageAt) { this.lastMessageAt = lastMessageAt; }

    public Company getCompany() { return company; }
    public void setCompany(Company company) { this.company = company; }
}