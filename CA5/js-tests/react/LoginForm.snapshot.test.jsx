import React from 'react';
import renderer from 'react-test-renderer';
import LoginForm from '../../js/react/LoginForm';

test('matches the approved LoginForm snapshot', () => {
    const tree = renderer.create(<LoginForm onSubmit={() => {}} />).toJSON();

    expect(tree).toMatchSnapshot();
});
