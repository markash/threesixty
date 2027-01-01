package com.github.markash.threesixty.country.domain;

import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

/**
 * ISO reference data for a country. Table: {@code <prefix>Country}, partition key is the
 * ISO 3166-1 alpha-2 code.
 */
@DynamoDbBean
public class Country {

    public static final String TABLE = "Country";

    private int number;
    private String commonName;
    private String formalName;
    private String type;
    private String subType;
    private String sovereignty;
    private String capital;
    private String currencyCode;
    private String currencyName;
    private String telephoneCode;
    private String iso316612LetterCode;
    private String iso316613LetterCode;
    private String countryCode;
    private String tldCode;

    public Country() {}

    public Country(int number, String commonName, String formalName, String type, String subType, String sovereignty,
                   String capital, String currencyCode, String currencyName, String telephoneCode, String iso316612LetterCode,
                   String iso316613LetterCode, String countryCode, String tldCode) {
        this.number = number;
        this.commonName = commonName;
        this.formalName = formalName;
        this.type = type;
        this.subType = subType;
        this.sovereignty = sovereignty;
        this.capital = capital;
        this.currencyCode = currencyCode;
        this.currencyName = currencyName;
        this.telephoneCode = telephoneCode;
        this.iso316612LetterCode = iso316612LetterCode;
        this.iso316613LetterCode = iso316613LetterCode;
        this.countryCode = countryCode;
        this.tldCode = tldCode;
    }

    @DynamoDbPartitionKey
    public String getIso316612LetterCode() { return iso316612LetterCode; }
    public void setIso316612LetterCode(String iso316612LetterCode) { this.iso316612LetterCode = iso316612LetterCode; }

    public int getNumber() { return number; }
    public void setNumber(int number) { this.number = number; }

    public String getCommonName() { return commonName; }
    public void setCommonName(String commonName) { this.commonName = commonName; }

    public String getFormalName() { return formalName; }
    public void setFormalName(String formalName) { this.formalName = formalName; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getSubType() { return subType; }
    public void setSubType(String subType) { this.subType = subType; }

    public String getSovereignty() { return sovereignty; }
    public void setSovereignty(String sovereignty) { this.sovereignty = sovereignty; }

    public String getCapital() { return capital; }
    public void setCapital(String capital) { this.capital = capital; }

    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }

    public String getCurrencyName() { return currencyName; }
    public void setCurrencyName(String currencyName) { this.currencyName = currencyName; }

    public String getTelephoneCode() { return telephoneCode; }
    public void setTelephoneCode(String telephoneCode) { this.telephoneCode = telephoneCode; }

    public String getIso316613LetterCode() { return iso316613LetterCode; }
    public void setIso316613LetterCode(String iso316613LetterCode) { this.iso316613LetterCode = iso316613LetterCode; }

    public String getCountryCode() { return countryCode; }
    public void setCountryCode(String countryCode) { this.countryCode = countryCode; }

    public String getTldCode() { return tldCode; }
    public void setTldCode(String tldCode) { this.tldCode = tldCode; }

    @Override
    public String toString() {
        final String formalNameSection = formalName != null ? " (" + formalName + ")" : "";
        return commonName == null ? "null" : commonName + formalNameSection;
    }
}
