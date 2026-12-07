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

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.eclipse.esmf.ame.constants.ApplicationConstants;
import org.eclipse.esmf.ame.exceptions.FileNotFoundException;
import org.eclipse.esmf.ame.exceptions.FileReadException;
import org.eclipse.esmf.ame.security.FileNameSanitizer;
import org.eclipse.esmf.ame.services.PackageService;
import org.eclipse.esmf.ame.services.models.AasImportCandidate;
import org.eclipse.esmf.ame.services.models.Version;

import io.micronaut.http.HttpHeaders;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.MediaType;
import io.micronaut.http.annotation.Consumes;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Header;
import io.micronaut.http.annotation.Part;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.Produces;
import io.micronaut.http.annotation.QueryValue;
import io.micronaut.http.multipart.CompletedFileUpload;
import org.apache.commons.io.FilenameUtils;

/**
 * Controller class that supports the importing and exporting of the Aspect Model packages.
 */
@Controller( "package" )
public class PackageController {
   private final PackageService packageService;
   private final FileNameSanitizer fileNameSanitizer;

   public PackageController( final PackageService packageService, final FileNameSanitizer fileNameSanitizer ) {
      this.packageService = packageService;
      this.fileNameSanitizer = fileNameSanitizer;
   }

   /**
    * Exports an Aspect Model package based on the provided URN.
    *
    * @param urn - HTTP headers containing the URN of the Aspect Model.
    * @return A HttpResponse containing the exported package as a byte array.
    */
   @Get( "/export" )
   @Produces( MediaType.APPLICATION_ZIP )
   public HttpResponse<byte[]> exportPackage( @Header( ApplicationConstants.Headers.URN ) final Optional<String> urn ) {
      final Optional<String> optionalUrn = urn.map( fileNameSanitizer::sanitize );

      final String aspectModelUrn = optionalUrn.orElseThrow(
            () -> new FileNotFoundException( ApplicationConstants.ErrorMessages.SPECIFY_ASPECT_MODEL_URN ) );

      return HttpResponse.ok().header( HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=package.zip" )
            .body( packageService.exportPackage( aspectModelUrn ) ).contentType( MediaType.APPLICATION_ZIP );
   }

   /**
    * Imports a zip file containing Aspect Models.
    *
    * @param zipFile - The zip file containing Aspect Model files.
    * @param workspace - The target workspace, the active workspace if empty.
    * @return A HttpResponse indicating the result of the import operation.
    * @throws FileReadException if the uploaded file is not in ZIP format.
    */
   @Post( "/import" )
   @Consumes( MediaType.MULTIPART_FORM_DATA )
   public HttpResponse<Map<String, List<Version>>> importPackage( @Part( "zipFile" ) final CompletedFileUpload zipFile,
         @QueryValue( ApplicationConstants.Headers.WORKSPACE ) final Optional<String> workspace ) {
      final String extension = FilenameUtils.getExtension( zipFile.getFilename() );

      if ( !extension.equalsIgnoreCase( "zip" ) ) {
         throw new FileReadException(
               String.format( "The selected file '%s' is not in ZIP format. Please upload a .zip package.", zipFile.getFilename() ) );
      }

      return HttpResponse.ok( packageService.importPackage( zipFile, workspace.orElse( null ) ) );
   }

   /**
    * Lists the Aspect Models that would be created from the submodel templates of an Asset Administration Shell file.
    *
    * @param aasFile - The AAS file (AASX, AAS XML or AAS JSON).
    * @param workspace - The target workspace, the default workspace if empty.
    * @return A HttpResponse containing one candidate per submodel template.
    */
   @Post( "/import-aas/preview" )
   @Consumes( MediaType.MULTIPART_FORM_DATA )
   public HttpResponse<List<AasImportCandidate>> previewAasImport( @Part( "aasFile" ) final CompletedFileUpload aasFile,
         @QueryValue( ApplicationConstants.Headers.WORKSPACE ) final Optional<String> workspace ) {
      return HttpResponse.ok( packageService.previewAasImport( aasFile, workspace.orElse( null ) ) );
   }

   /**
    * Converts the submodel templates of an Asset Administration Shell file into Aspect Models and stores them in a workspace.
    *
    * @param aasFile - The AAS file (AASX, AAS XML or AAS JSON).
    * @param workspace - The target workspace, the default workspace if empty.
    * @return A HttpResponse containing the imported models grouped by namespace and version.
    */
   @Post( "/import-aas" )
   @Consumes( MediaType.MULTIPART_FORM_DATA )
   public HttpResponse<Map<String, List<Version>>> importAas( @Part( "aasFile" ) final CompletedFileUpload aasFile,
         @QueryValue( ApplicationConstants.Headers.WORKSPACE ) final Optional<String> workspace ) {
      return HttpResponse.ok( packageService.importAas( aasFile, workspace.orElse( null ) ) );
   }

   /**
    * Backs up workspace files into a package.
    *
    * @param workspace - The workspace to back up, the active workspace if empty.
    * @return HttpStatus 201 if the backup succeeded.
    */
   @Post( uri = "/backup-workspace", consumes = MediaType.ALL )
   public HttpResponse<String> backupWorkspace( @QueryValue( ApplicationConstants.Headers.WORKSPACE ) final Optional<String> workspace ) {
      packageService.backupWorkspace( workspace.orElse( null ) );
      return HttpResponse.status( HttpStatus.CREATED );
   }
}
