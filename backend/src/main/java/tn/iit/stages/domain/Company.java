package tn.iit.stages.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "companies")
public class Company {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String name;

	private String sector;

	private String address;

	private String contactName;

	private String contactEmail;

	private String contactPhone;

	protected Company() {
	}

	public Company(String name, String sector, String address, String contactName, String contactEmail,
			String contactPhone) {
		set(name, sector, address, contactName, contactEmail, contactPhone);
	}

	public void update(String name, String sector, String address, String contactName, String contactEmail,
			String contactPhone) {
		set(name, sector, address, contactName, contactEmail, contactPhone);
	}

	private void set(String name, String sector, String address, String contactName, String contactEmail,
			String contactPhone) {
		this.name = name;
		this.sector = sector;
		this.address = address;
		this.contactName = contactName;
		this.contactEmail = contactEmail;
		this.contactPhone = contactPhone;
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public String getSector() {
		return sector;
	}

	public String getAddress() {
		return address;
	}

	public String getContactName() {
		return contactName;
	}

	public String getContactEmail() {
		return contactEmail;
	}

	public String getContactPhone() {
		return contactPhone;
	}

}
