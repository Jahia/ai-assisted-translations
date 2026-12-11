import {createSite, createUser, deleteSite, deleteUser, grantRoles} from '@jahia/cypress';

// A translator works in the languages of their role. CI registers no translation service, so a call that
// passes the language check answers "No translation service available" and never reaches DeepL or OpenAI.
describe('translation languages of a user', () => {
    const siteKey = 'translateLanguagesSite';
    const homePath = `/sites/${siteKey}/home`;
    const translator = {username: 'germanTranslator', password: 'password'};
    const editor = {username: 'siteEditor', password: 'password'};
    const editLanguageMessage = 'Not allowed to edit this content in';

    const translateNode = (targetLocale: string, client = cy.apolloClient(translator)) => client.apollo({
        mutationFile: 'graphql/translateNodeTo.graphql',
        variables: {path: homePath, sourceLocale: 'en', targetLocale},
        errorPolicy: 'all'
    });

    const messagesOf = (result: any): string[] => (result.errors || []).map((error: any) => String(error.message));

    // The call went past the language of the user: it has a result, or the provider is missing.
    const expectProviderReached = (result: any) => {
        const messages = messagesOf(result).join(' | ');
        expect(messages).not.to.contain(editLanguageMessage);
        expect(Boolean(result.data?.jcr?.mutateNode?.translateNode) || messages.includes('No translation service available'),
            `a result or the provider message, got: ${messages}`).to.equal(true);
    };

    before(() => {
        createSite(siteKey, {
            languages: 'en,fr,de',
            templateSet: 'dx-base-demo-templates',
            serverName: 'localhost',
            locale: 'en'
        });
        createUser(translator.username, translator.password);
        grantRoles(`/sites/${siteKey}`, ['translator-de'], translator.username, 'USER');
        createUser(editor.username, editor.password);
        grantRoles(`/sites/${siteKey}`, ['editor'], editor.username, 'USER');
    });

    after(() => {
        deleteSite(siteKey);
        deleteUser(translator.username);
        deleteUser(editor.username);
    });

    it('translates a page into a language of the translator', () => {
        translateNode('de').should(expectProviderReached);
    });

    it('answers with an error for a page in another language', () => {
        translateNode('fr').should((result: any) => {
            expect(messagesOf(result).join(' | ')).to.contain(`${editLanguageMessage} fr`);
            expect(result.data?.jcr?.mutateNode?.translateNode).not.to.exist;
        });
    });

    it('answers with an error for one property in another language', () => {
        cy.apolloClient(translator).apollo({
            mutationFile: 'graphql/translatePropertyTo.graphql',
            variables: {path: homePath, propertyName: 'jcr:title', sourceLocale: 'en', targetLocale: 'fr'},
            errorPolicy: 'all'
        }).should((result: any) => {
            expect(messagesOf(result).join(' | ')).to.contain(`${editLanguageMessage} fr`);
        });
    });

    it('translates a page into every language of the site for an editor', () => {
        translateNode('fr', cy.apolloClient(editor)).should(expectProviderReached);
        translateNode('de', cy.apolloClient(editor)).should(expectProviderReached);
    });

    it('translates a page into any language of the site for an administrator', () => {
        translateNode('fr', cy.apolloClient()).should(expectProviderReached);
    });
});
