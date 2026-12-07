/*
 * Copyright (c) 2026 Robert Bosch Manufacturing Solutions GmbH
 *
 * See the AUTHORS file(s) distributed with this work for
 * additional information regarding authorship.
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * SPDX-License-Identifier: MPL-2.0
 */

package org.eclipse.esmf.ame.api;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Optional;

import org.eclipse.esmf.ame.MediaTypeExtension;
import org.eclipse.esmf.ame.constants.ApplicationConstants;
import org.eclipse.esmf.ame.exceptions.GenerationException;
import org.eclipse.esmf.ame.exceptions.UriNotDefinedException;
import org.eclipse.esmf.ame.services.GenerateService;
import org.eclipse.esmf.aspectmodel.generator.diagram.DiagramGenerationConfig;
import org.eclipse.esmf.aspectmodel.generator.openapi.OpenApiSchemaGenerationConfig;
import org.eclipse.esmf.aspectmodel.generator.openapi.PagingOption;
import org.eclipse.esmf.aspectmodel.generator.sql.SqlGenerationConfig;

import io.micronaut.http.HttpHeaders;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.MediaType;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Header;
import io.micronaut.http.annotation.Part;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.Produces;
import io.micronaut.http.annotation.QueryValue;
import io.micronaut.http.multipart.CompletedFileUpload;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.dataformat.yaml.YAMLFactory;

/**
 * Controller class that supports the generation of the aspect model into other formats.
 */
@Controller( "generate" )
public class GenerateController {
   private final GenerateService generateService;

   public GenerateController( final GenerateService generateService ) {
      this.generateService = generateService;
   }

   private URI parseAndValidateUri( final Optional<String> optionalUri ) {
      final String uriString = optionalUri.orElseThrow(
            () -> new UriNotDefinedException( ApplicationConstants.ErrorMessages.INVALID_URI_FORMAT ) );
      try {
         return new URI( uriString );
      } catch ( final URISyntaxException e ) {
         throw new UriNotDefinedException( "Invalid URI format: " + e.getMessage() );
      }
   }

   /**
    * This Method is used to generate a documentation of the aspect model
    *
    * @param aspectModel the Aspect Model Data
    * @param language the language for the generated documentation
    * @return the aspect model definition as documentation html file.
    */
   @Post( uri = "/documentation", consumes = { MediaType.MULTIPART_FORM_DATA, "application/json" } )
   @Produces( MediaType.TEXT_HTML )
   public HttpResponse<byte[]> generateHtml( @Header( ApplicationConstants.Headers.URI ) final Optional<String> optionalUri,
         @Part( "aspectModel" ) final CompletedFileUpload aspectModel, @QueryValue( defaultValue = "en" ) final String language ) {
      final URI uri = parseAndValidateUri( optionalUri );
      return HttpResponse.ok( generateService.generateHtmlDocument( aspectModel, uri, language ) );
   }

   /**
    * This Method is used to generate a JSON Schema of the aspect model
    *
    * @param aspectModel The Aspect Model Data
    * @param language the language of the generated JSON schema
    * @return The JSON Schema
    */
   @Post( uri = "/json-schema", consumes = { MediaType.MULTIPART_FORM_DATA, "application/json" } )
   public HttpResponse<String> jsonSchema( @Header( ApplicationConstants.Headers.URI ) final Optional<String> optionalUri,
         @Part( "aspectModel" ) final CompletedFileUpload aspectModel, @QueryValue( defaultValue = "en" ) final String language ) {
      final URI uri = parseAndValidateUri( optionalUri );
      return HttpResponse.ok( generateService.jsonSchema( aspectModel, uri, language ) );
   }

   /**
    * This Method is used to generate a sample JSON Payload of the aspect model
    *
    * @param aspectModel the Aspect Model Data
    * @return The JSON Sample Payload
    */
   @Post( uri = "/json-sample", consumes = MediaType.MULTIPART_FORM_DATA )
   @Produces( MediaType.APPLICATION_JSON )
   public HttpResponse<Object> jsonSample( @Header( ApplicationConstants.Headers.URI ) final Optional<String> optionalUri,
         @Part( "aspectModel" ) final CompletedFileUpload aspectModel ) {
      final URI uri = parseAndValidateUri( optionalUri );
      return HttpResponse.ok( generateService.sampleJSONPayload( aspectModel, uri ) );
   }

   /**
    * Handles the request to generate an AASX file based on the given aspect model.
    *
    * @param aspectModel The model provided in the request body used to generate the AASX file.
    * @return A {@link HttpResponse} containing the result of the AASX file generation.
    */
   @Post( uri = "/aasx", consumes = MediaType.MULTIPART_FORM_DATA )
   @Produces( MediaTypeExtension.APPLICATION_AASX )
   public HttpResponse<byte[]> generateAasx( @Header( ApplicationConstants.Headers.URI ) final Optional<String> optionalUri,
         @Part( "aspectModel" ) final CompletedFileUpload aspectModel ) {
      final URI uri = parseAndValidateUri( optionalUri );
      return HttpResponse.ok( generateService.generateAASXFile( aspectModel, uri ) );
   }

   /**
    * Handles the request to generate an AAS XML file based on the provided aspect model.
    *
    * @param aspectModel The model provided in the request body used to generate the AAS XML file.
    * @return A {@link HttpResponse} containing the result of the AAS XML file generation.
    */
   @Post( uri = "/aas-xml", consumes = MediaType.MULTIPART_FORM_DATA )
   @Produces( MediaType.APPLICATION_XML )
   public HttpResponse<String> generateAasXml( @Header( ApplicationConstants.Headers.URI ) final Optional<String> optionalUri,
         @Part( "aspectModel" ) final CompletedFileUpload aspectModel ) {
      final URI uri = parseAndValidateUri( optionalUri );
      return HttpResponse.ok( generateService.generateAasXmlFile( aspectModel, uri ) );
   }

   /**
    * Handles the request to generate an AAS JSON file based on the provided aspect model.
    *
    * @param aspectModel The model provided in the request body used to generate the AAS JSON file.
    * @return A {@link String} containing the result of the AAS JSON file generation.
    */
   @Post( uri = "/aas-json", consumes = MediaType.MULTIPART_FORM_DATA )
   public HttpResponse<String> generateAasJson( @Header( ApplicationConstants.Headers.URI ) final Optional<String> optionalUri,
         @Part( "aspectModel" ) final CompletedFileUpload aspectModel ) {
      final URI uri = parseAndValidateUri( optionalUri );
      return HttpResponse.ok( generateService.generateAasJsonFile( aspectModel, uri ) );
   }

   /**
    * Renders the Aspect Model as a diagram.
    *
    * @param aspectModel the Aspect Model Data
    * @param language the language used for element labels
    * @param format the image format of the diagram (SVG or PNG)
    * @return the rendered diagram
    */
   @Post( uri = "/diagram", consumes = MediaType.MULTIPART_FORM_DATA )
   @Produces( { MediaTypeExtension.IMAGE_SVG_VALUE, MediaType.IMAGE_PNG } )
   public HttpResponse<byte[]> generateDiagram( @Header( ApplicationConstants.Headers.URI ) final Optional<String> optionalUri,
         @Part( "aspectModel" ) final CompletedFileUpload aspectModel, @QueryValue( defaultValue = "en" ) final String language,
         @QueryValue( defaultValue = "SVG" ) final DiagramGenerationConfig.Format format ) {
      final URI uri = parseAndValidateUri( optionalUri );
      final String contentType = format == DiagramGenerationConfig.Format.PNG ? MediaType.IMAGE_PNG : MediaTypeExtension.IMAGE_SVG_VALUE;
      return HttpResponse.ok( generateService.generateDiagram( aspectModel, uri, language, format ) ).contentType( contentType );
   }

   /**
    * Generates a denormalized SQL table definition of the Aspect Model.
    *
    * @param aspectModel the Aspect Model Data
    * @param language the language used for table and column comments
    * @param dialect the SQL dialect of the generated statement
    * @return the SQL DDL statement
    */
   @Post( uri = "/sql", consumes = MediaType.MULTIPART_FORM_DATA )
   @Produces( MediaType.TEXT_PLAIN )
   public HttpResponse<String> generateSql( @Header( ApplicationConstants.Headers.URI ) final Optional<String> optionalUri,
         @Part( "aspectModel" ) final CompletedFileUpload aspectModel, @QueryValue( defaultValue = "en" ) final String language,
         @QueryValue( defaultValue = "POSTGRESQL" ) final SqlGenerationConfig.Dialect dialect ) {
      final URI uri = parseAndValidateUri( optionalUri );
      return HttpResponse.ok( generateService.generateSql( aspectModel, uri, language, dialect ) );
   }

   /**
    * Generates a JSON-LD representation of the Aspect Model.
    *
    * @param aspectModel the Aspect Model Data
    * @return the JSON-LD document
    */
   @Post( uri = "/json-ld", consumes = MediaType.MULTIPART_FORM_DATA )
   @Produces( MediaTypeExtension.APPLICATION_LD_JSON )
   public HttpResponse<String> generateJsonLd( @Header( ApplicationConstants.Headers.URI ) final Optional<String> optionalUri,
         @Part( "aspectModel" ) final CompletedFileUpload aspectModel ) {
      final URI uri = parseAndValidateUri( optionalUri );
      return HttpResponse.ok( generateService.generateJsonLd( aspectModel, uri ) );
   }

   /**
    * This method is used to generate Java classes for the Aspect Model, packaged as a ZIP archive.
    *
    * @param aspectModel the Aspect Model Data
    * @param packageName the Java package of the generated classes; derived from the namespace if empty
    * @param staticMetaModel if set to true, the static meta model classes are generated in addition to the POJOs
    * @param jacksonAnnotations if set to true, the classes are annotated for JSON (de-)serialization with Jackson
    * @return the ZIP archive containing the Java source files
    */
   @Post( uri = "/java", consumes = MediaType.MULTIPART_FORM_DATA )
   @Produces( MediaType.APPLICATION_ZIP )
   public HttpResponse<byte[]> generateJavaClasses( @Header( ApplicationConstants.Headers.URI ) final Optional<String> optionalUri,
         @Part( "aspectModel" ) final CompletedFileUpload aspectModel, @QueryValue( defaultValue = "" ) final String packageName,
         @QueryValue( defaultValue = "false" ) final boolean staticMetaModel,
         @QueryValue( defaultValue = "true" ) final boolean jacksonAnnotations ) {
      final URI uri = parseAndValidateUri( optionalUri );
      final byte[] javaClasses = generateService.generateJavaClasses( aspectModel, uri, packageName, staticMetaModel, jacksonAnnotations );

      return HttpResponse.ok().header( HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"java-classes.zip\"" )
            .body( javaClasses ).contentType( MediaType.APPLICATION_ZIP );
   }

   /**
    * This method is used to generate a sample payload of the Aspect Model in the Apache Parquet format.
    *
    * @param aspectModel the Aspect Model Data
    * @return the Parquet file
    */
   @Post( uri = "/parquet-payload", consumes = MediaType.MULTIPART_FORM_DATA )
   @Produces( MediaTypeExtension.APPLICATION_PARQUET )
   public HttpResponse<byte[]> generateParquetPayload( @Header( ApplicationConstants.Headers.URI ) final Optional<String> optionalUri,
         @Part( "aspectModel" ) final CompletedFileUpload aspectModel ) {
      final URI uri = parseAndValidateUri( optionalUri );
      return HttpResponse.ok( generateService.generateParquetPayload( aspectModel, uri ) );
   }

   /**
    * This method is used to generate an OpenAPI specification of the Aspect Model
    *
    * @param aspectModel the Aspect Model Data
    * @param language the language of the generated OpenAPI specification
    * @param output the format of the OpenAPI specification (json or yaml)
    * @param baseUrl the base URL for the Aspect API
    * @param includeQueryApi if set to true, a path section for the Query API Endpoint of the Aspect API will be
    * included in the specification
    * @param useSemanticVersion if set to true, the complete semantic version of the Aspect Model will be used as
    * the version of the API, otherwise only the major part of the Aspect Version is used as the version of the
    * API.
    * @param pagingOption if defined, the chosen paging type will be in the JSON.
    * @param includeCrud if set to true, CRUD operations will be included in the specification
    * @param includePost if set to true, POST operations will be included in the specification
    * @param includePut if set to true, PUT operations will be included in the specification
    * @param includePatch if set to true, PATCH operations will be included in the specification
    * @param resourcePath the resource path for the API
    * @param ymlProperties additional YAML properties for the OpenAPI specification
    * @param jsonProperties additional JSON properties for the OpenAPI specification
    * @return The OpenAPI specification
    */
   @Post( uri = "/open-api-spec", consumes = MediaType.MULTIPART_FORM_DATA, produces = MediaType.APPLICATION_JSON )
   @Produces( { MediaType.APPLICATION_YAML, MediaType.APPLICATION_JSON } )
   public HttpResponse<String> openApiSpec( @Header( ApplicationConstants.Headers.URI ) final Optional<String> optionalUri,
         @Part( "aspectModel" ) final CompletedFileUpload aspectModel, @QueryValue( defaultValue = "en" ) final String language,
         @QueryValue( defaultValue = "yaml" ) final String output,
         @QueryValue( defaultValue = "https://www.eclipse.org" ) final String baseUrl,
         @QueryValue( defaultValue = "false" ) final boolean includeQueryApi,
         @QueryValue( defaultValue = "false" ) final boolean useSemanticVersion,
         @QueryValue( defaultValue = "TIME_BASED_PAGING" ) final PagingOption pagingOption,
         @QueryValue( defaultValue = "false" ) final boolean includeCrud, @QueryValue( defaultValue = "false" ) final boolean includePost,
         @QueryValue( defaultValue = "false" ) final boolean includePut, @QueryValue( defaultValue = "false" ) final boolean includePatch,
         @QueryValue( defaultValue = "" ) final String resourcePath, @QueryValue( defaultValue = "" ) final String ymlProperties,
         @QueryValue( defaultValue = "" ) final String jsonProperties ) {
      final URI uri = parseAndValidateUri( optionalUri );

      final Optional<String> properties = !resourcePath.isEmpty() && ( !ymlProperties.isEmpty() || !jsonProperties.isEmpty() ) ?
            Optional.of( !ymlProperties.isEmpty() ? ymlProperties : jsonProperties ) :
            Optional.empty();

      final String openApiOutput = generateOpenApiSpec( language, uri, aspectModel, baseUrl, includeQueryApi,
            useSemanticVersion, pagingOption, resourcePath, includeCrud, includePost, includePut, includePatch, properties, output );

      final String contentType = output.equalsIgnoreCase( ApplicationConstants.OutputFormats.JSON ) ? MediaType.APPLICATION_JSON : MediaType.APPLICATION_YAML;

      return HttpResponse.ok( openApiOutput ).contentType( contentType );
   }

   private String generateOpenApiSpec( final String language, final URI uri, final CompletedFileUpload aspectModel, final String baseUrl,
         final boolean includeQueryApi, final boolean useSemanticVersion, final PagingOption pagingOption, final String resourcePath,
         final boolean includeCrud, final boolean includePost, final boolean includePut, final boolean includePatch,
         final Optional<String> properties, final String output ) {

      final ObjectMapper objectMapper = output.equals( ApplicationConstants.OutputFormats.JSON ) ? new ObjectMapper() : new ObjectMapper( new YAMLFactory() );

      final OpenApiSchemaGenerationConfig config = createOpenApiSchemaGenerationConfig( language, baseUrl, useSemanticVersion, resourcePath,
            pagingOption, includeQueryApi, includeCrud, includePost, includePut, includePatch, properties, objectMapper );

      return output.equals( ApplicationConstants.OutputFormats.JSON ) ?
            generateService.generateJsonOpenApiSpec( aspectModel, uri, config ) :
            generateService.generateYamlOpenApiSpec( aspectModel, uri, config );
   }

   private OpenApiSchemaGenerationConfig createOpenApiSchemaGenerationConfig( final String language, final String baseUrl,
         final boolean useSemanticVersion, final String resourcePath, final PagingOption pagingOption, final boolean includeQueryApi,
         final boolean includeCrud, final boolean includePost, final boolean includePut, final boolean includePatch,
         final Optional<String> properties, final ObjectMapper objectMapper ) {
      final ObjectNode propertiesNode;
      try {
         propertiesNode = objectMapper.readValue( properties.orElse( "{}" ), ObjectNode.class );
      } catch ( final Exception e ) {
         throw new GenerationException( "Invalid OpenAPI properties format: " + e.getMessage(), e );
      }

      return new OpenApiSchemaGenerationConfig( Locale.forLanguageTag( language ), false, useSemanticVersion, baseUrl, null, null, null,
            resourcePath, propertiesNode, pagingOption, includeQueryApi, includeCrud, includePost, includePut, includePatch, null );
   }

   /**
    * This method is used to generate an AsyncApi specification of the Aspect Model
    *
    * @param aspectModel the Aspect Model Data
    * @param language the language of the generated AsyncApi specification
    * @param output the format of the AsyncApi specification (JSON or YAML)
    * @param applicationId Sets the application id, e.g. an identifying URL
    * @param channelAddress Sets the channel address (i.e., for MQTT, the topic's name)
    * @param useSemanticVersion if set to true, the complete semantic version of the Aspect Model will be used as
    * the version of the API, otherwise only the major part of the Aspect Version is used as the version of the
    * API.
    * @param writeSeparateFiles Create separate files for each schema
    * @return The AsyncApi specification
    */
   @Post( uri = "/async-api-spec", consumes = MediaType.MULTIPART_FORM_DATA )
   @Produces( { MediaType.APPLICATION_YAML, MediaType.APPLICATION_JSON, MediaType.APPLICATION_ZIP } )
   public HttpResponse<byte[]> asyncApiSpec( @Header( ApplicationConstants.Headers.URI ) final Optional<String> optionalUri,
         @Part( "aspectModel" ) final CompletedFileUpload aspectModel, @QueryValue( defaultValue = "en" ) final String language,
         @QueryValue( defaultValue = "yaml" ) final String output, @QueryValue( defaultValue = "" ) final String applicationId,
         @QueryValue( defaultValue = "" ) final String channelAddress,
         @QueryValue( defaultValue = "false" ) final boolean useSemanticVersion,
         @QueryValue( defaultValue = "false" ) final boolean writeSeparateFiles ) {
      final URI uri = parseAndValidateUri( optionalUri );
      final byte[] asyncApiSpec = generateService.generateAsyncApiSpec( aspectModel, uri, language, output, applicationId,
            channelAddress, useSemanticVersion, writeSeparateFiles );

      return buildResponse( asyncApiSpec, writeSeparateFiles, output );
   }

   private HttpResponse<byte[]> buildResponse( final byte[] asyncApiSpec, final boolean writeSeparateFiles, final String output ) {
      if ( writeSeparateFiles ) {
         return HttpResponse.ok().header( HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"async-api-package.zip\"" )
               .body( asyncApiSpec ).contentType( MediaType.APPLICATION_ZIP );
      }

      final String contentType = output.equalsIgnoreCase( ApplicationConstants.OutputFormats.JSON ) ? MediaType.APPLICATION_JSON : MediaType.APPLICATION_YAML;

      return HttpResponse.ok( asyncApiSpec ).contentType( contentType );
   }
}
