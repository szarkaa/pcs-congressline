'use strict';

var gulp = require('gulp'),
    rev = require('gulp-rev'),
    plumber = require('gulp-plumber'),
    flatten = require('gulp-flatten'),
    replace = require('gulp-replace'),
    changed = require('gulp-changed');

var handleErrors = require('./handle-errors');
var config = require('./config');

module.exports = {
    i18n: i18n,
    languages: languages,
    fonts: fonts,
    common: common,
    swagger: swagger,
    images: images,
    vendor: vendor
}

var yorc = require('../.yo-rc.json')['generator-jhipster'];

function i18n() {
    return gulp.src(config.app + 'i18n/**')
        .pipe(plumber({errorHandler: handleErrors}))
        .pipe(changed(config.dist + 'i18n/'))
        .pipe(gulp.dest(config.dist + 'i18n/'));
}

function languages() {
    var locales = yorc.languages.map(function (locale) {
        return config.vendor + 'angular-i18n/angular-locale_' + locale + '.js';
    });
    return gulp.src(locales)
        .pipe(plumber({errorHandler: handleErrors}))
        .pipe(changed(config.app + 'i18n/'))
        .pipe(gulp.dest(config.app + 'i18n/'));
}

function fontsVendor() {
    return gulp.src(config.vendor + 'bootstrap/fonts/*.*', { encoding: false })
        .pipe(plumber({errorHandler: handleErrors}))
        .pipe(changed(config.dist + 'content/fonts/'))
        .pipe(rev())
        .pipe(gulp.dest(config.dist + 'content/fonts/'))
        .pipe(rev.manifest(config.revManifest, {
            base: config.dist,
            merge: true
        }))
        .pipe(gulp.dest(config.dist));
}

function fontsApp() {
    // Excludes content/vendor/**: those files are mirrored copies (see vendor() below) of
    // vendor packages' own font files, already served from their own paths that each
    // package's bundled CSS url()s expect (e.g. summernote's via copy:summernote-fonts).
    // Sweeping them in here too would rev/rename them into content/fonts/, but
    // gulp-rev-replace rewrites filenames wherever they appear by basename alone - so it
    // would rename the references inside the bundled vendor CSS to hashed names that don't
    // exist at the path the CSS actually resolves to, breaking those assets in prod builds
    // (gulp serve never runs rev/revReplace, so this only surfaces after `gulp build`).
    return gulp.src([config.app + 'content/**/*.{woff,woff2,svg,ttf,eot,otf}',
        '!' + config.app + 'content/vendor/**'], { encoding: false })
        .pipe(plumber({errorHandler: handleErrors}))
        .pipe(changed(config.dist + 'content/fonts/'))
        .pipe(flatten())
        .pipe(rev())
        .pipe(gulp.dest(config.dist + 'content/fonts/'))
        .pipe(rev.manifest(config.revManifest, {
            base: config.dist,
            merge: true
        }))
        .pipe(gulp.dest(config.dist));
}

// event-stream's es.merge() used to combine these two streams into one task, but its old
// stream implementation isn't compatible with the vinyl-fs streams gulp 5 produces.
// gulp.parallel() is the native, actively-maintained replacement for "run independently,
// task completes when both do" - no extra dependency needed at all. Wrapped in a plain
// function declaration (rather than `var fonts = gulp.parallel(...)`) so it hoists the same
// way the other exports in this file do, since module.exports is assembled above.
function fonts(done) {
    return gulp.parallel(fontsVendor, fontsApp)(done);
}

function common() {
    // allowEmpty: .htaccess has never existed in this repo; newer glob-stream (pulled in by
    // gulp 5) is stricter than gulp 3's bundled version about missing literal globs.
    return gulp.src([config.app + 'robots.txt', config.app + 'favicon.ico', config.app + '.htaccess'], { dot: true, allowEmpty: true })
        .pipe(plumber({errorHandler: handleErrors}))
        .pipe(changed(config.dist))
        .pipe(gulp.dest(config.dist));
}

function swaggerDistFiles() {
    return gulp.src([config.vendor + 'swagger-ui/dist/**',
         '!' + config.vendor + 'swagger-ui/dist/index.html',
         '!' + config.vendor + 'swagger-ui/dist/swagger-ui.min.js',
         '!' + config.vendor + 'swagger-ui/dist/swagger-ui.js'], { encoding: false })
        .pipe(plumber({errorHandler: handleErrors}))
        .pipe(changed(config.swaggerDist))
        .pipe(gulp.dest(config.swaggerDist));
}

function swaggerIndex() {
    return gulp.src(config.app + 'swagger-ui/index.html')
        .pipe(plumber({errorHandler: handleErrors}))
        .pipe(changed(config.swaggerDist))
        .pipe(replace('../content/vendor/swagger-ui/dist/', ''))
        .pipe(replace('swagger-ui.js', 'lib/swagger-ui.min.js'))
        .pipe(gulp.dest(config.swaggerDist));
}

function swaggerMinJs() {
    return gulp.src(config.vendor + 'swagger-ui/dist/swagger-ui.min.js')
        .pipe(plumber({errorHandler: handleErrors}))
        .pipe(changed(config.swaggerDist + 'lib/'))
        .pipe(gulp.dest(config.swaggerDist + 'lib/'));
}

// Same event-stream -> gulp.parallel() replacement as fonts() above.
function swagger(done) {
    return gulp.parallel(swaggerDistFiles, swaggerIndex, swaggerMinJs)(done);
}

// Mirrors the curated vendor file list (plus swagger-ui's whole dist/, which has its own
// standalone static page outside the main index.html inject flow) from node_modules/ into
// a real folder under the webapp root, so both `gulp serve` and the index.html built by
// inject:vendor can reference them as normal static assets - the same convenience
// bower_components/ used to give us for free, since node_modules/ itself isn't servable.
function vendor() {
    // Beyond the curated main-file list, a couple of packages' CSS references sibling
    // asset files via relative url() that also need to be mirrored for those icons/fonts
    // to resolve: bootstrap's glyphicon font files, and summernote's own icon font.
    // bootstrap.css lives at dist/css/bootstrap.css, so its '../fonts/...' resolves to
    // dist/fonts/ - NOT the package's top-level fonts/ (same content, wrong path).
    var siblingAssets = [
        config.vendor + 'bootstrap/dist/fonts/**',
        config.vendor + 'summernote/dist/font/**'
    ];
    var globs = config.vendorSrcJs.concat(config.vendorSrcCss, siblingAssets, [config.vendor + 'swagger-ui/dist/**']);
    return gulp.src(globs, { base: config.vendor, encoding: false })
        .pipe(plumber({errorHandler: handleErrors}))
        .pipe(changed(config.app + config.vendorDest))
        .pipe(gulp.dest(config.app + config.vendorDest));
}

// Scoped to our actual runtime deps (not devDependencies) so this doesn't sweep up
// icons from random build-tool packages the way a bare node_modules/**/*.{...} glob would.
// Destination stays named "bower_components" because that's the relative path some
// vendor CSS files (e.g. summernote's) bake into their own url(...) references.
function images() {
    var pkgNames = Object.keys(require('../package.json').dependencies);
    var globs = pkgNames.map(function (name) {
        return config.vendor + name + '/**/*.{gif,jpg,png}';
    });
    return gulp.src(globs, { base: config.vendor, encoding: false })
        .pipe(plumber({errorHandler: handleErrors}))
        .pipe(changed(config.dist +  'bower_components'))
        .pipe(gulp.dest(config.dist +  'bower_components'));
}
